import os from 'node:os';

const APP = 'USER-SERVICE';
const HEARTBEAT_SECONDS = 30;

/**
 * Eureka client. Spring has a library for this; Eureka is also a simple REST API, so here we call it:
 * register (POST), "I am alive" every 30 seconds (PUT), and leave (DELETE).
 * The gateway then finds this service with lb://user-service.
 */
export class EurekaClient {
  constructor(eurekaUrl, port) {
    this.url = `${eurekaUrl.replace(/\/?$/, '/')}apps/${APP}`;
    this.port = port;
    // A PC's Wi-Fi address changes, so in dev we announce 127.0.0.1 (like the other services)
    this.host = process.env.EUREKA_INSTANCE_IP ?? '127.0.0.1';
    this.instanceId = `${os.hostname()}:user-service:${port}`;
  }

  async start() {
    await this.beat();
    this.timer = setInterval(() => this.beat(), HEARTBEAT_SECONDS * 1000);
  }

  async stop() {
    clearInterval(this.timer);
    await this.send('DELETE', `/${this.instanceId}`).catch(() => {});
  }

  /** A 404 means that Eureka does not know us (first call, or Eureka was restarted): register. */
  async beat() {
    try {
      const response = await this.send('PUT', `/${this.instanceId}`);
      if (response.status !== 404) return;
      const registered = await this.send('POST', '', { instance: this.description() });
      console.log(registered.ok ? 'Registered in Eureka' : `Eureka answered ${registered.status}`);
    } catch (error) {
      console.warn(`Eureka is not available, new try in ${HEARTBEAT_SECONDS} s (${error.message})`);
    }
  }

  send(method, path, body) {
    return fetch(this.url + path, {
      method,
      headers: { 'Content-Type': 'application/json' },
      body: body && JSON.stringify(body),
      signal: AbortSignal.timeout(5000),
    });
  }

  description() {
    const home = `http://${this.host}:${this.port}`;
    return {
      instanceId: this.instanceId,
      app: APP,
      hostName: this.host,
      ipAddr: this.host,
      vipAddress: 'user-service',
      secureVipAddress: 'user-service',
      status: 'UP',
      port: { $: this.port, '@enabled': 'true' },
      securePort: { $: 443, '@enabled': 'false' },
      homePageUrl: `${home}/`,
      statusPageUrl: `${home}/actuator/health`,
      healthCheckUrl: `${home}/actuator/health`,
      dataCenterInfo: {
        '@class': 'com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo',
        name: 'MyOwn',
      },
      leaseInfo: { renewalIntervalInSecs: HEARTBEAT_SECONDS, durationInSecs: 90 },
    };
  }
}
