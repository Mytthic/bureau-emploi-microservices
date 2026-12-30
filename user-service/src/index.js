import { createApp } from './app.js';
import { keycloakVerifier } from './auth.js';
import { loadConfig } from './config.js';
import { EurekaClient } from './eureka.js';
import { UserEvents } from './events.js';
import { KeycloakAdmin } from './keycloak.js';
import { NotificationsConsumer } from './notifications.consumer.js';
import { NotificationsService } from './notifications.js';
import { NotificationsRepository } from './notifications.repository.js';
import { UsersRepository } from './users.repository.js';
import { UsersService } from './users.service.js';

try {
  const config = await loadConfig();
  const { repository, db, client } = await UsersRepository.connect(config.mongoUrl);
  const events = new UserEvents(config.rabbit);
  const service = new UsersService(new KeycloakAdmin(config.keycloak), repository, events);
  const notifications = new NotificationsService(await NotificationsRepository.open(db), service);
  const consumer = new NotificationsConsumer(config.rabbit, notifications);
  const eureka = new EurekaClient(config.eurekaUrl, config.port);

  const app = createApp(service, notifications, keycloakVerifier(config.issuer, config.keysUrl));
  const server = app.listen(config.port, async (error) => {
    if (error) {
      console.error(`user-service cannot start: ${error.message}`);
      process.exit(1);
    }
    console.log(`user-service started on port ${config.port}`);
    await eureka.start();
    await consumer.start();
  });

  const stop = async () => {
    await eureka.stop();
    server.close();
    await consumer.stop();
    await events.close();
    await client.close();
    process.exit(0);
  };
  process.on('SIGINT', stop);
  process.on('SIGTERM', stop);
} catch (error) {
  console.error(`user-service cannot start: ${error.message}`);
  console.error('Check that Docker (MongoDB, Keycloak) and the Config Server are running.');
  process.exit(1);
}
