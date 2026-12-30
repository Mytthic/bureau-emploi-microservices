const LATEST = 20;

/**
 * The collection "notifications" of MongoDB. One document = one notification of one user:
 *   { _id: "<event id>:<user id>", userId, icon, title, text, link, read, createdAt }
 */
export class NotificationsRepository {
  constructor(collection) {
    this.notifications = collection;
  }

  static async open(db) {
    const collection = db.collection('notifications');
    await collection.createIndex({ userId: 1, createdAt: -1 });
    return new NotificationsRepository(collection);
  }

  async save({ id, ...values }) {
    await this.notifications.updateOne(
      { _id: id },
      { $setOnInsert: { ...values, read: false, createdAt: new Date() } },
      { upsert: true },
    );
  }

  countUnread(userId) {
    return this.notifications.countDocuments({ userId, read: false });
  }

  async latest(userId) {
    const documents = await this.notifications.find({ userId }).sort({ createdAt: -1 }).limit(LATEST).toArray();
    return documents.map(({ _id, userId, ...values }) => ({ id: _id, ...values }));
  }

  async markAllRead(userId) {
    await this.notifications.updateMany({ userId, read: false }, { $set: { read: true } });
  }

  /** All of them, or only the ones created up to a date. */
  async deleteOf(userId, until) {
    await this.notifications.deleteMany(until ? { userId, createdAt: { $lte: until } } : { userId });
  }
}
