/**
 * To run ONCE on a computer where the Keycloak realm already exists:   npm run setup-keycloak
 * (a new realm is imported with all of this already inside).
 *
 * 1. Creates the client "user-service", with the right to manage the users of this realm only.
 * 2. Closes the sign-up page of Keycloak: the website has its own, where you choose your role.
 * 3. Gives the login page the design of the website (docker/keycloak/themes).
 * 4. Hides "Forgot password?" while Keycloak has no email server: the link could not work.
 *
 * It uses the Keycloak admin login of docker/.env. You can run it again without any problem.
 */
import { readFileSync } from 'node:fs';

const REALM_FILE = new URL('../../docker/keycloak/realm/bureau-emploi-realm.json', import.meta.url);
const ENV_FILE = new URL('../../docker/.env', import.meta.url);
const KEYCLOAK = process.env.KEYCLOAK_URL ?? 'http://localhost:8180';
const ADMIN = `${KEYCLOAK}/admin/realms/bureau-emploi`;

const env = { ...readEnv(), ...process.env };
const token = await login();

const wanted = JSON.parse(readFileSync(REALM_FILE, 'utf8'));
const client = wanted.clients.find((c) => c.clientId === 'user-service');
const roleNames = wanted.users.find((u) => u.serviceAccountClientId === 'user-service').clientRoles['realm-management'];

if ((await find('user-service')) === undefined) {
  await call('POST', '/clients', client);
  console.log('Client user-service created');
} else {
  console.log('Client user-service already exists');
}

const account = await call('GET', `/clients/${(await find('user-service')).id}/service-account-user`);
const management = await find('realm-management');
const roles = await call('GET', `/clients/${management.id}/roles`);
await call(
  'POST',
  `/users/${account.id}/role-mappings/clients/${management.id}`,
  roles.filter((role) => roleNames.includes(role.name)),
);
console.log(`Rights given: ${roleNames.join(', ')}`);

const canSendEmails = Boolean((await call('GET', '')).smtpServer?.host);
await call('PUT', '', {
  realm: 'bureau-emploi',
  registrationAllowed: false,
  loginTheme: wanted.loginTheme,
  ...(!canSendEmails && { resetPasswordAllowed: false }),
});
console.log('Sign-up page of Keycloak closed (the website has its own)');
console.log(`Design of the login page: ${wanted.loginTheme}`);

async function find(clientId) {
  return (await call('GET', `/clients?clientId=${clientId}`))[0];
}

async function login() {
  const response = await fetch(`${KEYCLOAK}/realms/master/protocol/openid-connect/token`, {
    method: 'POST',
    body: new URLSearchParams({
      grant_type: 'password',
      client_id: 'admin-cli',
      username: env.KEYCLOAK_ADMIN,
      password: env.KEYCLOAK_ADMIN_PASSWORD,
    }),
  });
  if (!response.ok) throw new Error('Keycloak refused the admin login of docker/.env');
  return (await response.json()).access_token;
}

async function call(method, path, body) {
  const response = await fetch(ADMIN + path, {
    method,
    headers: { Authorization: `Bearer ${token}`, 'Content-Type': 'application/json' },
    body: body && JSON.stringify(body),
  });
  if (!response.ok) throw new Error(`${method} ${path} -> ${response.status} ${await response.text()}`);
  const text = await response.text();
  return text ? JSON.parse(text) : undefined;
}

function readEnv() {
  const lines = readFileSync(ENV_FILE, 'utf8').split(/\r?\n/);
  return Object.fromEntries(
    lines.filter((l) => /^\w+=/.test(l)).map((l) => [l.slice(0, l.indexOf('=')), l.slice(l.indexOf('=') + 1).trim()]),
  );
}
