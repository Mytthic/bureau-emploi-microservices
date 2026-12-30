import { ApiError } from './errors.js';
import { ROLES } from './roles.js';

const DEFAULT_ROLES = 'default-roles-bureau-emploi';
const TECHNICAL_ROLES = ['offline_access', 'uma_authorization'];

/**
 * Calls the "Admin REST API" of Keycloak. The passwords and the roles stay in Keycloak:
 * this service never stores a password.
 * It logs in with its own client (user-service), created by scripts/setup-keycloak.js.
 */
export class KeycloakAdmin {
  constructor({ realmUrl, clientId, clientSecret }) {
    this.tokenUrl = `${realmUrl}/protocol/openid-connect/token`;
    this.adminUrl = realmUrl.replace('/realms/', '/admin/realms/');
    this.clientId = clientId;
    this.clientSecret = clientSecret;
  }

  /** Creates the account with its password and its role. Returns the id of the new user. */
  async createUser({ username, firstName, lastName, email, password, role }, temporaryPassword) {
    const response = await this.call('POST', '/users', {
      username,
      firstName,
      lastName,
      email,
      emailVerified: false,
      enabled: true,
      credentials: [{ type: 'password', value: password, temporary: temporaryPassword }],
    });
    const id = response.headers.get('location').split('/').pop();
    try {
      await this.setRole(id, role);
    } catch (error) {
      await this.call('DELETE', `/users/${id}`).catch(() => {}); // never leave an account without its role
      throw error;
    }
    return id;
  }

  async updateUser(id, changes) {
    await this.call('PUT', `/users/${id}`, changes);
  }

  /**
   * One user = one business role. Keycloak gives "default-roles-bureau-emploi" to every new user and it
   * contains CANDIDAT, so it is removed: otherwise a recruiter would also be a candidate.
   */
  async setRole(id, role) {
    const path = `/users/${id}/role-mappings/realm`;
    const all = await this.json('GET', '/roles');
    const current = await this.json('GET', path);
    const wanted = [role, ...TECHNICAL_ROLES];
    const removed = current.filter((r) => r.name === DEFAULT_ROLES || (ROLES.includes(r.name) && r.name !== role));
    await this.call('POST', path, all.filter((r) => wanted.includes(r.name)));
    if (removed.length > 0) await this.call('DELETE', path, removed);
  }

  async deleteUser(id) {
    await this.call('DELETE', `/users/${id}`);
  }

  /** Ends the sessions of the user: they must log in again. */
  async logout(id) {
    await this.call('POST', `/users/${id}/logout`);
  }

  async findUser(id) {
    const user = await this.json('GET', `/users/${id}`);
    const roles = await this.json('GET', `/users/${id}/role-mappings/realm/composite`);
    return toUser(user, roles.map((r) => r.name));
  }

  /** All the users with their role. */
  async listUsers() {
    const [users, ...members] = await Promise.all([
      this.json('GET', '/users?max=1000'),
      ...ROLES.map((role) => this.json('GET', `/roles/${role}/users?max=1000`)),
    ]);
    const rolesOf = (id) => ROLES.filter((_, i) => members[i].some((member) => member.id === id));
    return users.map((user) => {
      const roles = rolesOf(user.id);
      // Signed up on the Keycloak page: the role CANDIDAT comes from the default roles
      return toUser(user, roles.length > 0 ? roles : ['CANDIDAT']);
    });
  }

  // ------------------------------------------------------------------ HTTP

  async json(method, path) {
    return (await this.call(method, path)).json();
  }

  async call(method, path, body) {
    const response = await this.fetch(this.adminUrl + path, {
      method,
      headers: {
        Authorization: `Bearer ${await this.token()}`,
        'Content-Type': 'application/json',
      },
      body: body && JSON.stringify(body),
    });
    if (response.ok) return response;

    const answer = await response.json().catch(() => ({}));
    const message = answer.errorMessage ?? answer.error ?? '';
    if (response.status === 409) {
      throw new ApiError(409, /email/i.test(message) ? 'This email is already used' : 'This username is already used');
    }
    if (response.status === 404) throw new ApiError(404, 'User not found');
    if (response.status === 400) throw new ApiError(400, 'Keycloak refused these values. Check the form.');
    console.error(`Keycloak: ${method} ${path} -> ${response.status} ${message}`);
    throw new ApiError(503, 'The accounts are not available right now');
  }

  /** The token of user-service itself, kept until 30 seconds before its end. */
  async token() {
    if (this.current && this.current.until > Date.now()) return this.current.value;
    const response = await this.fetch(this.tokenUrl, {
      method: 'POST',
      body: new URLSearchParams({
        grant_type: 'client_credentials',
        client_id: this.clientId,
        client_secret: this.clientSecret,
      }),
    });
    if (!response.ok) {
      console.error('Keycloak refused the client user-service. Did you run "npm run setup-keycloak"?');
      throw new ApiError(503, 'The accounts are not available right now');
    }
    const { access_token, expires_in } = await response.json();
    this.current = { value: access_token, until: Date.now() + (expires_in - 30) * 1000 };
    return access_token;
  }

  async fetch(url, options) {
    try {
      return await fetch(url, { ...options, signal: AbortSignal.timeout(10_000) });
    } catch (error) {
      console.error(`Keycloak cannot be reached: ${error.message}`);
      throw new ApiError(503, 'The accounts are not available right now');
    }
  }
}

/** If a user has several roles, the strongest one is shown. */
function toUser(user, roles) {
  return {
    id: user.id,
    username: user.username,
    firstName: user.firstName ?? '',
    lastName: user.lastName ?? '',
    email: user.email ?? '',
    enabled: user.enabled,
    role: ROLES.findLast((role) => roles.includes(role)) ?? null,
    createdAt: user.createdTimestamp ? new Date(user.createdTimestamp) : null, // the test users have no date
  };
}
