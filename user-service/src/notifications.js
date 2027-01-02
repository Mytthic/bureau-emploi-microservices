/**
 * Which event of RabbitMQ gives which notifications, and to whom. No database and no network here.
 *
 * Three rules:
 *  - a person is told what the OTHERS did, never what they have just done themselves;
 *  - each notification opens the page where the person can read more or act;
 *  - a confidential event (request for help, review) has no detail: only "something is waiting for you".
 */
const offerOf = (e) => [e.jobTitle, e.companyName].filter(Boolean).join(', ');
const training = (e) => e.trainingTitle ?? 'Open the page to see it';
const candidate = (e) => e.candidateName ?? 'A candidate';

const when = new Intl.DateTimeFormat('en-US', {
  month: 'short',
  day: 'numeric',
  hour: '2-digit',
  minute: '2-digit',
  hourCycle: 'h23',
  timeZone: 'UTC',
});
/** The event has the local time of the interview, without time zone: we write it as it is. */
const interview = (e) =>
  [e.jobTitle, e.scheduledAt && when.format(new Date(`${e.scheduledAt}Z`))].filter(Boolean).join(', ');

/** `to` = the id of one user, `role` = everybody who has this role. */
const toCandidate = (icon, title, text, link) => (e) => ({ to: e.candidateId, icon, title, text, link });
const toRecruiter = (icon, title, text, link) => (e) => ({ to: e.recruiterId, icon, title, text, link });
const toTrainer = (icon, title, text, link) => (e) => ({ to: e.trainerId, icon, title, text, link });
const toAuthor = (icon, title, text, link) => (e) => ({ to: e.authorId, icon, title, text, link });
const toAgent = (icon, title, text, link) => (e) => ({ to: e.agentId, icon, title, text, link });
const toAgents = (icon, title, text, link) => () => ({ role: 'AGENT_MEDIATION', icon, title, text, link });
const toAdmins = (icon, title, text, link) => () => ({ role: 'ADMIN', icon, title, text, link });

// The pages of the website
const application = (e) => `/applications/${e.applicationId}`;
const session = (e) => `/trainings/sessions/${e.sessionId}`;
const RECEIVED = '/applications/received';
const MY_OFFERS = '/jobs/mine';
const MY_TRAININGS = '/trainings/trainer';
const MY_ENROLLMENTS = '/trainings/my-enrollments';
const MY_REQUESTS = '/reputation/my-complaint-requests';
const AGENT_PROFILE = '/reputation/agent-profile';
const MY_REVIEWS = '/reputation/my-reviews';
const COMPANY_REVIEWS = '/reputation/company-reviews';
const RECOMMENDATIONS = '/reputation/recommendations';

/** Comments written by application-service. */
const INTERVIEW_PLANNED = 'Interview scheduled';
const ACCOUNT_DELETED = 'Account deleted';
/** After one of these, the recruiter does not expect anything from the candidate. */
const FINISHED = ['ACCEPTED', 'REJECTED', 'WITHDRAWN'];

/** A text or a link is a value, or a function of the event. */
const RULES = {
  // ---------------------------------------------------------------- applications and interviews (MS3)
  'application.submitted': [
    toRecruiter('assignment_ind', 'New application', (e) => `${candidate(e)} applied to ${e.jobTitle ?? 'your job offer'}`, application),
  ],
  'application.withdrawn': [
    toRecruiter('undo', 'Application withdrawn', (e) => `${candidate(e)} no longer applies to ${e.jobTitle ?? 'your job offer'}`, application),
  ],
  // The application no longer exists: the link opens the list. Without the name if the account is deleted
  'application.deleted': [
    toRecruiter('delete', 'Application deleted', (e) => `${e.comment === ACCOUNT_DELETED ? 'A candidate' : candidate(e)} no longer applies to ${e.jobTitle ?? 'your job offer'}`, RECEIVED),
  ],
  'application.under-review': [
    toCandidate('assignment_ind', 'Your application is under review', (e) => offerOf(e) || 'The recruiter is reading it', application),
  ],
  'application.shortlisted': [
    toCandidate('assignment_ind', 'You are on the shortlist', (e) => offerOf(e) || 'Your application is one of the best ones', application),
  ],
  'application.interviewing': [
    toCandidate('event', 'Your application is at the interview step', (e) => offerOf(e) || 'The recruiter will send you a date', application),
  ],
  'application.accepted': [
    toCandidate('celebration', 'Your application was accepted', (e) => offerOf(e) || 'Congratulations!', application),
    toAgents('work_history', 'New hire to confirm', (e) => [candidate(e), e.companyName].filter(Boolean).join(', '), '/reputation/follow-ups'),
  ],
  'application.rejected': [
    toCandidate('assignment_ind', 'Your application was not accepted', (e) => offerOf(e) || 'You can apply to other job offers', application),
  ],
  'application.warned': [
    toCandidate('warning', 'Your application needs a correction', 'Read the message of the administrator', application),
  ],
  'interview.scheduled': [toCandidate('event', 'You have an interview', interview, application)],
  'interview.rescheduled': [toCandidate('update', 'Your interview has a new date', interview, application)],
  'interview.confirmed': [
    toRecruiter('event_available', 'Interview confirmed', (e) => `${candidate(e)}, ${interview(e)}`, application),
  ],
  'interview.reschedule-requested': [
    toRecruiter('update', 'Another date is requested', (e) => `${candidate(e)}, ${interview(e)}`, application),
  ],
  'interview.cancelled': [
    (e) =>
      e.cancelledBy === 'CANDIDATE'
        ? toRecruiter('event_busy', 'Interview cancelled', `${candidate(e)}, ${interview(e)}`, application)(e)
        : toCandidate('event_busy', 'Your interview was cancelled', interview, application)(e),
  ],

  // ---------------------------------------------------------------- job offers and companies (MS2)
  'recruiter.submitted': [toAdmins('domain', 'New company to verify', (e) => e.companyName, '/jobs/review')],
  'recruiter.verified': [toRecruiter('verified', 'Your company is verified', 'You can now create job offers', MY_OFFERS)],
  'recruiter.rejected': [
    toRecruiter('domain_disabled', 'Your company was not verified', 'Read the reason and correct your profile', '/account/profile'),
  ],
  'job.offer.submitted': [toAdmins('work', 'New job offer to review', offerOf, '/jobs/review')],
  'job.offer.approved': [toRecruiter('work', 'Your job offer was approved', (e) => `${e.jobTitle}: you can publish it`, MY_OFFERS)],
  'job.offer.rejected': [toRecruiter('work_off', 'Your job offer was refused', (e) => `${e.jobTitle}: read the reason`, MY_OFFERS)],
  'job.offer.expired': [toRecruiter('event_busy', 'Your job offer has expired', (e) => e.jobTitle, MY_OFFERS)],

  // ---------------------------------------------------------------- trainings (MS4)
  'trainer.deactivated': [toTrainer('person_off', 'Your trainer profile is deactivated', 'Your trainings are hidden. Contact the administrator', MY_TRAININGS)],
  'trainer.activated': [toTrainer('how_to_reg', 'Your trainer profile is active again', 'Your trainings are visible again', MY_TRAININGS)],
  'training.submitted': [toAdmins('school', 'New training to approve', training, '/trainings/admin')],
  'training.approved': [toTrainer('school', 'Your training was approved', training, MY_TRAININGS)],
  'training.rejected': [toTrainer('school', 'Your training was refused', (e) => `${training(e)}: read the reason`, MY_TRAININGS)],
  'training.archived': [toTrainer('archive', 'An administrator archived your training', training, MY_TRAININGS)],
  'training.enrollment-created': [
    toTrainer('person_add', 'New enrollment', (e) => `${candidate(e)} joins ${training(e)}`, session),
  ],
  'training.enrollment-cancelled': [
    toTrainer('person_remove', 'Enrollment cancelled', (e) => `${candidate(e)} leaves ${training(e)}`, session),
  ],
  'training.session-assigned': [toTrainer('event', 'You have a new session to run', training, session)],
  'training.session-changed': [
    toCandidate('update', 'Your training session has changed', (e) => `${training(e)}: check the dates and the place`, MY_ENROLLMENTS),
  ],
  'training.session-started': [toCandidate('play_circle', 'Your training has started', training, MY_ENROLLMENTS)],
  'training.session-cancelled': [toCandidate('event_busy', 'Your training session was cancelled', training, MY_ENROLLMENTS)],
  'training.completed': [
    toCandidate('grading', 'Your training result is ready', (e) => `${training(e)}: ${e.finalResult === 'PASSED' ? 'passed' : 'not passed'}`, MY_ENROLLMENTS),
  ],
  'certificate.issued': [toCandidate('workspace_premium', 'Your certificate is ready', training, MY_ENROLLMENTS)],

  // ---------------------------------------------------------------- follow-ups, requests for help, opinions (MS5)
  'follow-up.confirmed': [
    toCandidate('work_history', 'Your hire is confirmed', 'A mediation agent follows your first months', '/reputation/my-follow-ups'),
  ],
  'complaint-request.submitted': [
    toAgents('support_agent', 'New request for help', 'A candidate needs a mediation agent', '/reputation/complaint-requests'),
  ],
  'complaint-request.taken': [toCandidate('support_agent', 'An agent is reading your request for help', 'You will receive an answer soon', MY_REQUESTS)],
  'complaint-request.rejected': [toCandidate('support_agent', 'Your request for help was not accepted', 'Read the answer of the agent', MY_REQUESTS)],
  'complaint.opened': [
    (e) => toCandidate('support_agent', 'Your request for help was accepted', 'An agent opened an official complaint', MY_REQUESTS)({ candidateId: e.requesterKeycloakId }),
  ],
  'complaint.resolved': [toCandidate('support_agent', 'Your complaint is resolved', 'Read the result of the mediation', MY_REQUESTS)],
  'complaint.escalated': [toCandidate('gavel', 'Your complaint was sent to an authority', 'Read the explanation of the agent', MY_REQUESTS)],
  'agent.deactivated': [toAgent('person_off', 'Your agent profile is deactivated', 'Contact the administrator', AGENT_PROFILE)],
  'agent.activated': [toAgent('how_to_reg', 'Your agent profile is active again', 'You can handle cases again', AGENT_PROFILE)],
  'agent.cases-received': [
    toAgent('move_to_inbox', 'You received the cases of another agent', 'See your complaints and your follow-ups', '/reputation'),
  ],
  'review.submitted': [toAgents('rate_review', 'New review to check', 'A candidate wrote about a company', '/reputation/review-moderation')],
  'review.disputed': [toAgents('flag', 'A company contests a review', 'Decide if it stays on the website', '/reputation/review-moderation')],
  'review.published': [
    toCandidate('rate_review', 'Your review is published', 'Everybody can read it', MY_REVIEWS),
    // The company never learns who wrote it
    toRecruiter('rate_review', 'New review about your company', 'You can read it and reply', COMPANY_REVIEWS),
  ],
  'review.rejected': [toCandidate('rate_review', 'Your review was not published', 'Read the reason, you can correct it', MY_REVIEWS)],
  'review.replied': [toCandidate('reply', 'A company replied to your review', 'Read the answer', MY_REVIEWS)],
  'review.kept': [toRecruiter('rate_review', 'The review you contested stays', 'An agent checked it again', COMPANY_REVIEWS)],
  'review.removed': [
    toCandidate('rate_review', 'Your review was removed', 'The company contested it. Read the reason', MY_REVIEWS),
    toRecruiter('rate_review', 'The review you contested was removed', 'An agent checked it again', COMPANY_REVIEWS),
  ],
  'recommendation.submitted': [toAgents('thumb_up', 'New recommendation to check', 'It is about a candidate', '/reputation/recommendation-moderation')],
  'recommendation.disputed': [toAgents('flag', 'A candidate contests a recommendation', 'Decide if it stays', '/reputation/recommendation-moderation')],
  'recommendation.approved': [
    toCandidate('thumb_up', 'You have a new recommendation', 'Recruiters can now read it', RECOMMENDATIONS),
    toAuthor('thumb_up', 'Your recommendation was approved', 'Recruiters can now read it', RECOMMENDATIONS),
  ],
  'recommendation.rejected': [toAuthor('thumb_down', 'Your recommendation was not approved', 'Read the reason', RECOMMENDATIONS)],
  'recommendation.kept': [toCandidate('thumb_up', 'The recommendation you contested stays', 'An agent checked it again', RECOMMENDATIONS)],
  'recommendation.removed': [
    toCandidate('thumb_down', 'The recommendation you contested was removed', 'Recruiters can no longer read it', RECOMMENDATIONS),
    toAuthor('thumb_down', 'Your recommendation was removed', 'Read the reason', RECOMMENDATIONS),
  ],
};

/** The queue of user-service receives these events. */
export const KEYS = [...Object.keys(RULES), 'user.deleted'];


export function notificationsOf(key, event) {
  // "interview.scheduled" already tells the date
  if (key === 'application.interviewing' && event.comment === INTERVIEW_PLANNED) return [];
  if (key === 'application.deleted' && FINISHED.includes(event.oldStatus)) return [];
  const value = (field) => (typeof field === 'function' ? field(event) : field);
  return (RULES[key] ?? []).map((rule) => {
    const notification = rule(event);
    return { ...notification, text: value(notification.text) ?? '', link: value(notification.link) };
  });
}

/** Saves the notifications of an event, and gives them to their user. */
export class NotificationsService {
  constructor(repository, users) {
    this.repository = repository;
    this.users = users;
  }

  async handle(key, event) {
    if (key === 'user.deleted') return this.repository.deleteOf(event.userId);
    for (const { to, role, ...notification } of notificationsOf(key, event)) {
      const users = role ? await this.activeUsers(role) : [to].filter(Boolean);
      for (const userId of users) {
        // The same event can arrive twice: with the same id, it is saved only once
        await this.repository.save({ id: `${event.eventId}:${userId}`, userId, ...notification });
      }
    }
  }

  async activeUsers(role) {
    return (await this.users.list({ role })).filter((user) => user.enabled).map((user) => user.id);
  }

  async mine(user) {
    const [unread, items] = await Promise.all([
      this.repository.countUnread(user.id),
      this.repository.latest(user.id),
    ]);
    return { unread, items };
  }

  markAllRead(user) {
    return this.repository.markAllRead(user.id);
  }

  /** until = the newest one the user saw: a notification that arrives at this moment is not lost. */
  clear(user, until) {
    return this.repository.deleteOf(user.id, until);
  }
}
