import amqp from 'amqplib';
import { KEYS } from './notifications.js';

const EXCHANGE = 'bureau.exchange';
const QUEUE = 'user.notifications.queue';
const RETRY_MS = 5000;

/**
 * Listens to the events of the other services (RabbitMQ) and gives them to the NotificationsService.
 * If user-service is stopped, the messages wait in the queue. If RabbitMQ is stopped, we try again every 5 seconds.
 */
export class NotificationsConsumer {
  constructor(settings, service) {
    this.settings = settings;
    this.service = service;
  }

  async start() {
    if (this.stopped) return;
    try {
      const connection = await amqp.connect(this.settings, { timeout: 3000 });
      this.connection = connection;
      connection.on('error', () => {}); // "close" comes just after
      connection.on('close', () => this.startLater());
      const channel = await connection.createChannel();
      channel.on('error', () => connection.close().catch(() => {}));
      await channel.assertExchange(EXCHANGE, 'topic', { durable: true });
      await channel.assertQueue(QUEUE, { durable: true });
      for (const key of KEYS) await channel.bindQueue(QUEUE, EXCHANGE, key);
      await channel.prefetch(1);
      await channel.consume(QUEUE, (message) => message && this.receive(channel, message));
      console.log(`Listening to ${QUEUE}`);
    } catch (error) {
      console.warn(`RabbitMQ is not available, the notifications wait: ${error.message}`);
      if (this.connection) await this.connection.close().catch(() => {});
      else this.startLater();
    }
  }

  startLater() {
    this.connection = null;
    clearTimeout(this.timer);
    if (!this.stopped) this.timer = setTimeout(() => this.start(), RETRY_MS);
  }

  /** ack = done, the message leaves the queue. */
  async receive(channel, message) {
    let event;
    try {
      event = JSON.parse(message.content.toString());
    } catch {
      console.warn('A message that is not JSON was ignored');
      return channel.ack(message);
    }
    try {
      await this.service.handle(message.fields.routingKey, event);
      channel.ack(message);
    } catch (error) {
      console.error(`Notification not saved, new try in 5 seconds: ${error.message}`);
      setTimeout(() => {
        try {
          channel.nack(message); // back in the queue
        } catch {
          // the channel was closed: RabbitMQ gives the message again by itself
        }
      }, RETRY_MS);
    }
  }

  async stop() {
    this.stopped = true;
    clearTimeout(this.timer);
    await this.connection?.close().catch(() => {});
  }
}
