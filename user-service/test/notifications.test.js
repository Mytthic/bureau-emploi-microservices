import assert from 'node:assert/strict';
import { after, before, beforeEach, test } from 'node:test';
import { createApp } from '../src/app.js';
import { KEYS, NotificationsService, notificationsOf } from '../src/notifications.js';

const AHMED = '11111111-1111-4111-8111-111111111111';
const SARAH = '22222222-2222-4222-8222-222222222222';
const ADMIN = '99999999-9999-4999-8999-999999999999';
const MOHAMED = '44444444-4444-4444-8444-444444444444';
const NADIA = '33333333-3333-4333-8333-333333333333';

let saved, service, server, base;

/** MongoDB and the accounts are replaced by small fakes. */
const repository = {
  save: async (n) => void (saved.has(n.id) || saved.set(n.id, { ...n, read: false, createdAt: new Date() })),
  countUnread: async (userId) => [...saved.values()].filter((n) => n.userId === userId && !n.read).length,
  latest: async (userId) => [...saved.values()].filter((n) => n.userId === userId).reverse(),
  markAllRead: async (userId) => [...saved.values()].filter((n) => n.userId === userId).forEach((n) => (n.read = true)),
  deleteOf: async (userId, until) => [...saved.values()].filter((n) => n.userId === userId && !(n.createdAt > until)).forEach((n) => saved.delete(n.id)),
};
const users = {
  list: async ({ role }) => role === 'ADMIN' ? [{ id: ADMIN, enabled: true }] : [
    { id: NADIA, enabled: true },
    { id: 'blocked', enabled: false },
  ],
};
const verify = async (sub) => ({ sub, preferred_username: 'x', realm_access: { roles: [] } });

const application = {
  eventId: 'e1',
  applicationId: 'a1',
  candidateId: AHMED,
  candidateName: 'Ahmed Candidat',
  recruiterId: SARAH,
  jobTitle: 'Java Developer',
  companyName: 'TechCorp',
};
const of = async (id) => (await service.mine({ id })).items;

before(async () => {
  service = new NotificationsService(repository, users);
  server = createApp(null, service, verify).listen(0);
  await new Promise((resolve) => server.once('listening', resolve));
  base = `http://localhost:${server.address().port}/api/notifications`;
});
after(() => server.close());
beforeEach(() => (saved = new Map()));

test('the recruiter knows that a candidate applied', async () => {
  await service.handle('application.submitted', application);
  const [notification] = await of(SARAH);
  assert.equal(notification.text, 'Ahmed Candidat applied to Java Developer');
  assert.equal(notification.link, '/applications/a1');
  assert.equal((await of(AHMED)).length, 0);
});

test('the candidate knows each step of their application', async () => {
  for (const step of ['under-review', 'shortlisted', 'interviewing', 'rejected']) {
    await service.handle(`application.${step}`, { ...application, eventId: step });
  }
  assert.equal((await of(AHMED)).length, 4);
  assert.equal((await of(AHMED)).at(-1).title, 'Your application is under review');
});

test('an accepted application: one notification for the candidate, one for each active agent', async () => {
  await service.handle('application.accepted', application);
  assert.equal((await of(AHMED))[0].text, 'Java Developer, TechCorp');
  assert.equal((await of(NADIA))[0].title, 'New hire to confirm');
  assert.equal(saved.size, 2);
});

test('the same event received twice is saved once', async () => {
  await service.handle('application.submitted', application);
  await service.handle('application.submitted', application);
  assert.equal(saved.size, 1);
});

test('an event without the recruiter or the title does not stop the queue', async () => {
  await service.handle('application.submitted', { eventId: 'e2', applicationId: 'a2' });
  assert.equal(saved.size, 0);
  await service.handle('application.rejected', { eventId: 'e3', applicationId: 'a2', candidateId: AHMED });
  assert.equal((await of(AHMED))[0].text, 'You can apply to other job offers');
});

test('a request for help tells the agents, without any detail', async () => {
  await service.handle('complaint-request.submitted', { eventId: 'e4', requestId: 'r1' });
  assert.equal((await of(NADIA))[0].title, 'New request for help');
  await service.handle('complaint.opened', { eventId: 'e5', requesterKeycloakId: AHMED });
  assert.equal((await of(AHMED)).length, 1);
});

test('the admin knows what to check', async () => {
  await service.handle('job.offer.submitted', { eventId: 'e7', jobTitle: 'Java Developer', companyName: 'TechCorp' });
  await service.handle('training.submitted', { eventId: 'e8', trainingTitle: 'Docker' });
  assert.deepEqual((await of(ADMIN)).map((n) => n.link), ['/trainings/admin', '/jobs/review']);
  assert.equal(saved.size, 2);
});

test('every event gives a complete notification to somebody', () => {
  const event = {
    ...application, authorId: SARAH, trainerId: MOHAMED, agentId: NADIA, requesterKeycloakId: AHMED,
    sessionId: 's1', trainingTitle: 'Docker', scheduledAt: '2027-01-05T10:00:00',
  };
  for (const key of KEYS.filter((k) => k !== 'user.deleted')) {
    const notifications = notificationsOf(key, event);
    assert.ok(notifications.length > 0, key);
    for (const { to, role, icon, title, text, link } of notifications) {
      assert.ok((to || role) && icon && title && text, key);
      assert.match(link, /^\/[a-z]/, key);
      assert.doesNotMatch(text + link, /undefined|null/, key);
      assert.ok(title.length <= 45, `${key}: the title is too long`);
    }
  }
});

test('an interview: the other person is told, with the date', async () => {
  const event = { ...application, scheduledAt: '2027-01-05T10:00:00' };
  await service.handle('application.interviewing', { ...event, eventId: 'i0', comment: 'Interview scheduled' });
  await service.handle('interview.scheduled', { ...event, eventId: 'i1' });
  assert.deepEqual((await of(AHMED)).map((n) => n.text), ['Java Developer, Jan 5, 10:00']); // one, not two
  await service.handle('interview.cancelled', { ...event, eventId: 'i2', cancelledBy: 'CANDIDATE' });
  assert.equal((await of(SARAH))[0].title, 'Interview cancelled');
  await service.handle('interview.cancelled', { ...event, eventId: 'i3', cancelledBy: 'RECRUITER' });
  assert.equal((await of(AHMED))[0].title, 'Your interview was cancelled');
  assert.equal(saved.size, 3);
});

test('the trainer knows the decision of the admin and who enrolls', async () => {
  const event = { trainerId: MOHAMED, trainingTitle: 'Docker', candidateId: AHMED, candidateName: 'Ahmed Candidat', sessionId: 's1' };
  await service.handle('training.approved', { ...event, eventId: 't1' });
  await service.handle('training.enrollment-created', { ...event, eventId: 't2' });
  assert.deepEqual((await of(MOHAMED)).map((n) => n.text), ['Ahmed Candidat joins Docker', 'Docker']);
  assert.equal((await of(AHMED)).length, 0);
});

test('a review: the company never learns who wrote it', async () => {
  await service.handle('review.published', { eventId: 'r1', subjectId: 'x', candidateId: AHMED, recruiterId: SARAH });
  assert.equal((await of(AHMED))[0].title, 'Your review is published');
  assert.doesNotMatch(JSON.stringify((await of(SARAH))[0]), new RegExp(AHMED));
});

test('the notifications of a deleted account are erased', async () => {
  await service.handle('certificate.issued', { eventId: 'e6', candidateId: AHMED, trainingTitle: 'Docker' });
  await service.handle('user.deleted', { userId: AHMED });
  assert.equal(saved.size, 0);
});

test('I see only mine, and I can mark them as read', async () => {
  await service.handle('application.accepted', application);
  assert.equal((await fetch(base)).status, 401);
  const headers = { Authorization: `Bearer ${AHMED}` };
  const mine = await (await fetch(base, { headers })).json();
  assert.deepEqual([mine.unread, mine.items.length], [1, 1]);
  assert.equal((await fetch(`${base}/read`, { method: 'POST', headers })).status, 204);
  assert.equal((await (await fetch(base, { headers })).json()).unread, 0);
  assert.equal((await service.mine({ id: NADIA })).unread, 1);
});

test('I can clear mine, but not one that has just arrived, and not the ones of the others', async () => {
  await service.handle('application.accepted', application);
  const seen = (await of(AHMED))[0].createdAt;
  await service.handle('application.rejected', { ...application, eventId: 'later' });
  saved.get(`later:${AHMED}`).createdAt = new Date(seen.getTime() + 1);
  const options = { method: 'DELETE', headers: { Authorization: `Bearer ${AHMED}` } };
  assert.equal((await fetch(base, { method: 'DELETE' })).status, 401);
  assert.equal((await fetch(`${base}?until=yesterday`, options)).status, 400);
  assert.equal((await fetch(`${base}?until=${seen.toISOString()}`, options)).status, 204);
  assert.deepEqual((await of(AHMED)).map((n) => n.title), ['Your application was not accepted']);
  assert.equal((await of(NADIA)).length, 1);
});

test('the recruiter knows that an application was deleted, if it was not finished', async () => {
  const deleted = { ...application, oldStatus: 'SUBMITTED', comment: 'Deleted by the candidate' };
  await service.handle('application.deleted', { ...deleted, eventId: 'd1' });
  await service.handle('application.deleted', { ...deleted, eventId: 'd2', comment: 'Account deleted' });
  await service.handle('application.deleted', { ...deleted, eventId: 'd3', oldStatus: 'REJECTED' });
  assert.deepEqual((await of(SARAH)).map((n) => [n.text, n.link]), [
    ['A candidate no longer applies to Java Developer', '/applications/received'],
    ['Ahmed Candidat no longer applies to Java Developer', '/applications/received'],
  ]);
});
