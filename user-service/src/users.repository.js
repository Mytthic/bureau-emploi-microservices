import { MongoClient } from 'mongodb';

const HISTORY_SIZE = 20;

/**
 * The collection "users" of MongoDB. One document = one account, with its history inside:
 *   { _id: <Keycloak id>, username, firstName, lastName, email, role, enabled, createdAt,
 *     history: [ { action, by, at } ] }
 */
export class UsersRepository {
  constructor(collection) {
    this.users = collection;
  }

  static async connect(url) {
    const client = new MongoClient(url, { serverSelectionTimeoutMS: 5000 });
    await client.connect();
    return { repository: new UsersRepository(client.db().collection('users')), db: client.db(), client };
  }

  /** Copies the accounts of Keycloak here (created if missing). The history is not touched. */
  async saveAll(accounts) {
    if (accounts.length === 0) return;
    await this.users.bulkWrite(
      accounts.map(({ id, ...values }) => ({
        updateOne: { filter: { _id: id }, update: { $set: values }, upsert: true },
      })),
    );
  }

  async delete(id) {
    await this.users.deleteOne({ _id: id });
  }

  /** Forgets the accounts that were deleted in Keycloak. */
  async keepOnly(ids) {
    await this.users.deleteMany({ _id: { $nin: ids } });
  }

  async findAll({ role, search }) {
    const filter = {};
    if (role) filter.role = role;
    if (search) {
      const contains = { $regex: search.replace(/[.*+?^${}()|[\]\\]/g, '\\$&'), $options: 'i' };
      filter.$or = ['username', 'firstName', 'lastName', 'email'].map((key) => ({ [key]: contains }));
    }
    const documents = await this.users.find(filter).sort({ lastName: 1, firstName: 1 }).toArray();
    return documents.map(toAccount);
  }

  async findById(id) {
    const document = await this.users.findOne({ _id: id });
    return document && toAccount(document);
  }

  async addHistory(id, action, by) {
    await this.users.updateOne(
      { _id: id },
      { $push: { history: { $each: [{ action, by, at: new Date() }], $slice: -HISTORY_SIZE } } },
    );
  }
}

function toAccount({ _id, history = [], ...values }) {
  return { id: _id, ...values, lastChange: history.at(-1) ?? null };
}
