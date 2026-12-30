/**
 * Reads the configuration from the Config Server, like the Spring services do.
 * GET http://localhost:8888/user-service/default returns the content of
 * config-repo/user-service.yml and of config-repo/application.yml (shared settings).
 */
const CONFIG_SERVER = process.env.CONFIG_SERVER_URL ?? 'http://localhost:8888';

export async function loadConfig() {
  const response = await fetch(`${CONFIG_SERVER}/user-service/default`, {
    signal: AbortSignal.timeout(5000),
  });
  if (!response.ok) throw new Error(`Config Server answered ${response.status}`);
  const values = merge((await response.json()).propertySources);

  const get = (key) => {
    if (values[key] === undefined) throw new Error(`Missing setting in config-repo: ${key}`);
    return values[key];
  };
  const issuer = get('spring.security.oauth2.resourceserver.jwt.issuer-uri');
  return {
    port: Number(get('server.port')),
    mongoUrl: get('mongodb.url'),
    eurekaUrl: get('eureka.client.service-url.defaultZone'),
    issuer,
    keysUrl: get('spring.security.oauth2.resourceserver.jwt.jwk-set-uri'),
    keycloak: {
      realmUrl: get('keycloak.realm-url'),
      clientId: get('keycloak.client-id'),
      clientSecret: get('keycloak.client-secret'),
    },
    rabbit: {
      hostname: get('spring.rabbitmq.host'),
      port: Number(get('spring.rabbitmq.port')),
      username: get('spring.rabbitmq.username'),
      password: get('spring.rabbitmq.password'),
    },
  };
}

/** The first source wins (the file of the service comes before the shared file). */
export function merge(propertySources, env = process.env) {
  const values = Object.assign({}, ...propertySources.map((s) => s.source).reverse());
  for (const key of Object.keys(values)) values[key] = resolve(values[key], env);
  return values;
}

/** "${NAME:default}" -> the environment variable NAME, or the default value. */
function resolve(value, env) {
  if (typeof value !== 'string') return value;
  return value.replace(/\$\{([^:}]+)(?::([^}]*))?\}/g, (_, name, byDefault) => env[name] ?? byDefault ?? '');
}
