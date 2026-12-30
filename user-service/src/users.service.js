import { ApiError } from './errors.js';

/**
 * The rules of the accounts. Keycloak is always changed first (it decides who can log in),
 * then the copy in MongoDB, then the event for the other services.
 */
export class UsersService {
  constructor(keycloak, repository, events) {
    this.keycloak = keycloak;
    this.repository = repository;
    this.events = events;
  }

  /** A visitor signs up. */
  register(account) {
    return this.create(account, { by: account.username, action: 'Signed up' });
  }

  /** The admin creates an account. Keycloak asks for a new password at the first login. */
  createByAdmin(account, admin) {
    return this.create(account, { by: admin.username, action: 'Account created', temporaryPassword: true });
  }

  async create(account, { by, action, temporaryPassword = false }) {
    const id = await this.keycloak.createUser(account, temporaryPassword);
    return this.refresh(id, action, by, 'user.registered');
  }

  async myAccount(user) {
    return (await this.repository.findById(user.id)) ?? this.refresh(user.id);
  }

  async updateMyAccount(user, { firstName, lastName, email }) {
    await this.keycloak.updateUser(user.id, { firstName, lastName, email });
    return this.refresh(user.id, 'Profile changed', user.username, 'user.updated');
  }

  /**
   * The user closes their own account. They cannot log in any more, but nothing is lost:
   * the admin can activate the account again.
   */
  async deactivateMyAccount(user) {
    if (user.roles.includes('ADMIN')) throw new ApiError(409, 'An administrator cannot deactivate their own account');
    await this.keycloak.updateUser(user.id, { enabled: false });
    await this.keycloak.logout(user.id);
    await this.refresh(user.id, 'Deactivated by the user', user.username, 'user.updated');
  }

  /**
   * Deletes the account for ever. Two steps on purpose: only an account that is already blocked (or
   * deactivated by its user) can be deleted, so one wrong click never deletes somebody who works.
   */
  async delete(id, admin) {
    this.refuseMyself(id, admin);
    const account = await this.keycloak.findUser(id);
    if (account.enabled) throw new ApiError(409, 'Block this account before you delete it');
    await this.keycloak.deleteUser(id);
    await this.repository.delete(id);
    await this.events.publish('user.deleted', account);
    console.log(`Account ${account.username} deleted by ${admin.username}`);
  }

  /** The list always starts with a copy from Keycloak, so an account created there is here too. */
  async list(filters) {
    try {
      const accounts = await this.keycloak.listUsers();
      await this.repository.saveAll(accounts);
      await this.repository.keepOnly(accounts.map((a) => a.id));
    } catch (error) {
      if (error.status !== 503) throw error;
      console.warn('Keycloak is not available: the list comes from MongoDB only');
    }
    return this.repository.findAll(filters);
  }

  async setEnabled(id, enabled, admin) {
    this.refuseMyself(id, admin);
    await this.keycloak.updateUser(id, { enabled });
    if (!enabled) await this.keycloak.logout(id);
    return this.refresh(id, enabled ? 'Unblocked' : 'Blocked', admin.username, 'user.updated');
  }

  async setRole(id, role, admin) {
    this.refuseMyself(id, admin);
    await this.keycloak.setRole(id, role);
    await this.keycloak.logout(id); // the old role is written in the old token
    return this.refresh(id, 'Role changed', admin.username, 'user.updated');
  }

  /** So there is always at least one admin who can log in. */
  refuseMyself(id, admin) {
    if (id === admin.id) throw new ApiError(409, 'You cannot block or delete yourself, or change your own role');
  }

  /** Reads the account in Keycloak, copies it in MongoDB and tells the other services. */
  async refresh(id, action, by, event) {
    await this.repository.saveAll([await this.keycloak.findUser(id)]);
    if (action) await this.repository.addHistory(id, action, by);
    const account = await this.repository.findById(id);
    if (event) await this.events.publish(event, account);
    return account;
  }
}
