import assert from 'node:assert/strict';
import { after, before, beforeEach, test } from 'node:test';
import { errors } from 'jose';
import { createApp } from '../src/app.js';
import { ApiError } from '../src/errors.js';
import { UsersService } from '../src/users.service.js';

/** The real app and the real rules, with Keycloak, MongoDB and RabbitMQ replaced by small fakes. */
const AHMED = '11111111-1111-4111-8111-111111111111';
const ADMIN = '99999999-9999-4999-8999-999999999999';
const AMAL = {
  username: 'Amal',
  firstName: ' Amal ',
  lastName: 'Ben Ali',
  email: 'Amal@Example.com',
  password: 'secret123',
  role: 'RECRUTEUR',
};

let server, base, accounts, saved, events, loggedOut, keycloakDown;

const keycloak = {
  async createUser({ password, ...account }, temporary) {
    if ([...accounts.values()].some((a) => a.username === account.username)) {
      throw new ApiError(409, 'This username is already used');
    }
    const id = '22222222-2222-4222-8222-222222222222';
    accounts.set(id, { id, enabled: true, temporary, ...account });
    return id;
  },
  async updateUser(id, changes) {
    if (!accounts.has(id)) throw new ApiError(404, 'User not found');
    accounts.set(id, { ...accounts.get(id), ...changes });
  },
  setRole: async (id, role) => void accounts.set(id, { ...accounts.get(id), role }),
  deleteUser: async (id) => void accounts.delete(id),
  logout: async (id) => void loggedOut.push(id),
  async findUser(id) {
    if (!accounts.has(id)) throw new ApiError(404, 'User not found');
    return accounts.get(id);
  },
  async listUsers() {
    if (keycloakDown) throw new ApiError(503, 'The accounts are not available right now');
    return [...accounts.values()];
  },
};
const repository = {
  saveAll: async (list) => list.forEach((a) => saved.set(a.id, { ...saved.get(a.id), ...a })),
  delete: async (id) => void saved.delete(id),
  keepOnly: async (ids) => [...saved.keys()].filter((id) => !ids.includes(id)).forEach((id) => saved.delete(id)),
  findAll: async ({ role }) => [...saved.values()].filter((a) => !role || a.role === role),
  findById: async (id) => saved.get(id) ?? null,
  addHistory: async (id, action, by) => void saved.set(id, { ...saved.get(id), lastChange: { action, by } }),
};

/** The fake token is "<id> <role>". */
async function verify(token) {
  const [sub, role] = token.split('|');
  if (!role) throw new errors.JWSInvalid('bad token');
  return { sub, preferred_username: role.toLowerCase(), realm_access: { roles: [role] } };
}
const asAhmed = `${AHMED}|CANDIDAT`;
const asAdmin = `${ADMIN}|ADMIN`;

async function call(method, path, { token, body } = {}) {
  const response = await fetch(base + path, {
    method,
    headers: { 'Content-Type': 'application/json', ...(token && { Authorization: `Bearer ${token}` }) },
    body: body && JSON.stringify(body),
  });
  return { status: response.status, body: response.status === 204 ? null : await response.json() };
}

before(async () => {
  const publisher = { publish: async (key, account) => void events.push([key, account.username]) };
  server = createApp(new UsersService(keycloak, repository, publisher), null, verify).listen(0);
  await new Promise((resolve) => server.once('listening', resolve));
  base = `http://localhost:${server.address().port}`;
});
after(() => server.close());
beforeEach(() => {
  const ahmed = { id: AHMED, username: 'ahmed', firstName: 'Ahmed', lastName: 'C', email: 'a@x.test', role: 'CANDIDAT', enabled: true };
  accounts = new Map([[AHMED, ahmed], [ADMIN, { ...ahmed, id: ADMIN, username: 'admin', role: 'ADMIN' }]]);
  saved = new Map();
  events = [];
  loggedOut = [];
  keycloakDown = false;
});

test('a visitor signs up as a recruiter', async () => {
  const { status, body } = await call('POST', '/api/users/register', { body: AMAL });
  assert.equal(status, 201);
  assert.equal(body.role, 'RECRUTEUR');
  assert.deepEqual([body.username, body.firstName, body.email], ['amal', 'Amal', 'amal@example.com']);
  assert.equal(body.password, undefined);
  assert.deepEqual(events, [['user.registered', 'amal']]);
});

test('a visitor cannot become an admin or a mediation agent', async () => {
  for (const role of ['ADMIN', 'AGENT_MEDIATION', undefined, ['ADMIN']]) {
    const { status, body } = await call('POST', '/api/users/register', { body: { ...AMAL, role } });
    assert.equal(status, 400);
    assert.ok(body.fields.role);
  }
  assert.equal(accounts.size, 2);
});

test('each wrong field has its message', async () => {
  const body = { username: 'a b', firstName: ' ', lastName: '<b>', email: 'no', password: 'short', role: 'CANDIDAT' };
  const answer = await call('POST', '/api/users/register', { body });
  assert.equal(answer.status, 400);
  assert.deepEqual(Object.keys(answer.body.fields).sort(), ['email', 'firstName', 'lastName', 'password', 'username']);
  assert.equal((await call('POST', '/api/users/register')).status, 400);
});

test('a username is used once', async () => {
  await call('POST', '/api/users/register', { body: AMAL });
  const { status, body } = await call('POST', '/api/users/register', { body: AMAL });
  assert.equal(status, 409);
  assert.equal(body.message, 'This username is already used');
});

test('my account needs a valid token', async () => {
  assert.equal((await call('GET', '/api/users/me')).status, 401);
  assert.equal((await call('GET', '/api/users/me', { token: 'wrong' })).status, 401);
  assert.equal((await call('GET', '/api/users/me', { token: asAhmed })).body.username, 'ahmed');
});

test('I change my name and email, but not my role', async () => {
  const body = { firstName: 'Ahmed', lastName: 'Trabelsi', email: 'new@x.test', role: 'ADMIN', enabled: false };
  const answer = await call('PUT', '/api/users/me', { token: asAhmed, body });
  assert.equal(answer.status, 200);
  assert.deepEqual([answer.body.lastName, answer.body.email], ['Trabelsi', 'new@x.test']);
  assert.deepEqual([accounts.get(AHMED).role, accounts.get(AHMED).enabled], ['CANDIDAT', true]);
  assert.deepEqual(events, [['user.updated', 'ahmed']]);
});

test('only the admin sees the users', async () => {
  assert.equal((await call('GET', '/api/admin/users')).status, 401);
  assert.equal((await call('GET', '/api/admin/users', { token: asAhmed })).status, 403);
  assert.equal((await call('GET', '/api/admin/users', { token: asAdmin })).body.length, 2);
  assert.equal((await call('GET', '/api/admin/users?role=CANDIDAT', { token: asAdmin })).body.length, 1);
});

test('the list still works when Keycloak is stopped', async () => {
  await call('GET', '/api/admin/users', { token: asAdmin });
  keycloakDown = true;
  assert.equal((await call('GET', '/api/admin/users', { token: asAdmin })).body.length, 2);
});

test('the admin creates an agent with a first password to change', async () => {
  const body = { ...AMAL, role: 'AGENT_MEDIATION' };
  const answer = await call('POST', '/api/admin/users', { token: asAdmin, body });
  assert.equal(answer.status, 201);
  assert.equal(accounts.get(answer.body.id).temporary, true);
});

test('the admin blocks a user and changes a role: the user is logged out', async () => {
  const path = `/api/admin/users/${AHMED}`;
  const blocked = await call('PATCH', `${path}/enabled`, { token: asAdmin, body: { enabled: false } });
  assert.equal(blocked.body.enabled, false);
  assert.deepEqual(blocked.body.lastChange, { action: 'Blocked', by: 'admin' });
  const changed = await call('PUT', `${path}/role`, { token: asAdmin, body: { role: 'FORMATEUR' } });
  assert.equal(changed.body.role, 'FORMATEUR');
  assert.deepEqual(loggedOut, [AHMED, AHMED]);
  assert.equal((await call('PUT', `${path}/role`, { token: asAdmin, body: { role: 'BOSS' } })).status, 400);
});

test('the admin cannot block their own account', async () => {
  const body = { enabled: false };
  assert.equal((await call('PATCH', `/api/admin/users/${ADMIN}/enabled`, { token: asAdmin, body })).status, 409);
});

test('a user deactivates their own account, but not the admin', async () => {
  assert.equal((await call('POST', '/api/users/me/deactivate')).status, 401);
  assert.equal((await call('POST', '/api/users/me/deactivate', { token: asAhmed })).status, 204);
  assert.equal(accounts.get(AHMED).enabled, false);
  assert.equal(saved.get(AHMED).lastChange.action, 'Deactivated by the user');
  assert.deepEqual(loggedOut, [AHMED]);
  assert.equal((await call('POST', '/api/users/me/deactivate', { token: asAdmin })).status, 409);
});

test('the admin deletes an account, only after blocking it', async () => {
  const path = `/api/admin/users/${AHMED}`;
  assert.equal((await call('DELETE', path, { token: asAhmed })).status, 403);
  assert.equal((await call('DELETE', path, { token: asAdmin })).status, 409);
  assert.ok(accounts.has(AHMED));
  await call('PATCH', `${path}/enabled`, { token: asAdmin, body: { enabled: false } });
  assert.equal((await call('DELETE', path, { token: asAdmin })).status, 204);
  assert.ok(!accounts.has(AHMED) && !saved.has(AHMED));
  assert.deepEqual(events.at(-1), ['user.deleted', 'ahmed']);
  assert.equal((await call('DELETE', path, { token: asAdmin })).status, 404);
  assert.equal((await call('DELETE', `/api/admin/users/${ADMIN}`, { token: asAdmin })).status, 409);
});

test('an id that is not an id is refused', async () => {
  const body = { enabled: false };
  const path = '/api/admin/users/..%2F..%2Fclients/enabled';
  assert.equal((await call('PATCH', path, { token: asAdmin, body })).status, 404);
});

test('the documentation of the API is public', async () => {
  const { status, body } = await call('GET', '/v3/api-docs');
  assert.equal(status, 200);
  assert.ok(body.paths['/api/users/register'].post);
});

test('the numbers for Prometheus count the requests', async () => {
  await call('GET', '/api/users/me', { token: asAhmed });
  const text = await (await fetch(`${base}/actuator/prometheus`)).text();
  assert.match(text, /http_server_requests_seconds_count\{method="GET",uri="\/api\/users\/me\/",status="200"\}/);
});
