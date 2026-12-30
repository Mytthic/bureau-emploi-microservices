import amqp from 'amqplib';

const EXCHANGE = 'bureau.exchange';

/**
 * Tells the other services that an account was created or changed (RabbitMQ):
 * user.registered, user.updated and user.deleted. If RabbitMQ is stopped the action still works, only the event is lost.
 */
export class UserEvents {
  constructor(settings) {
    this.settings = settings;
  }

  async publish(routingKey, account) {
    try {
      const channel = await this.channel();
      const { id, username, firstName, lastName, email, role, enabled } = account;
      const body = { userId: id, username, firstName, lastName, email, role, enabled, occurredAt: new Date() };
      channel.publish(EXCHANGE, routingKey, Buffer.from(JSON.stringify(body)), {
        contentType: 'application/json',
        persistent: true,
      });
    } catch (error) {
      console.warn(`Event ${routingKey} not sent: ${error.message}`);
    }
  }

  /** One connection for all the events, opened at the first one and again if it was lost. */
  channel() {
    this.opening ??= this.open().catch((error) => {
      this.opening = null;
      throw error;
    });
    return this.opening;
  }

  async open() {
    this.connection = await amqp.connect(this.settings, { timeout: 3000 });
    const forget = () => (this.opening = null);
    this.connection.on('error', forget);
    this.connection.on('close', forget);
    const channel = await this.connection.createChannel();
    channel.on('error', forget);
    await channel.assertExchange(EXCHANGE, 'topic', { durable: true });
    return channel;
  }

  async close() {
    await this.connection?.close().catch(() => {});
  }
}
