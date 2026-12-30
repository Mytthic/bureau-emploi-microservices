import { ApiError } from './errors.js';
import { ROLES, SIGN_UP_ROLES } from './roles.js';

const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const USERNAME = /^[a-z0-9._-]{3,30}$/;

const text = (value) => (typeof value === 'string' ? value.trim() : '');

function name(value, label) {
  if (!value) return `${label} is required`;
  if (value.length > 100) return `${label}: maximum 100 characters`;
  if (/[<>"&$%!#?;:/\\{}()[\]=*|]/.test(value)) return `${label} contains a character that is not allowed`;
}

function email(value) {
  if (!value) return 'Email is required';
  if (value.length > 150 || !EMAIL.test(value)) return 'Email is not valid';
}

function password(value) {
  if (value.length < 8) return 'Password: at least 8 characters';
  if (value.length > 100) return 'Password: maximum 100 characters';
  if (!/\p{L}/u.test(value) || !/\d/.test(value)) return 'Password: at least one letter and one digit';
}

/** Throws a 400 with the message of each wrong field. */
function check(errors) {
  const fields = Object.fromEntries(Object.entries(errors).filter(([, message]) => message));
  const messages = Object.values(fields);
  if (messages.length > 0) throw new ApiError(400, messages.join('. '), fields);
}

/** Body of PUT /api/users/me. */
export function readProfile(body = {}) {
  const profile = {
    firstName: text(body.firstName),
    lastName: text(body.lastName),
    email: text(body.email).toLowerCase(),
  };
  check(profileErrors(profile));
  return profile;
}

/** Body of POST /api/users/register, and of POST /api/admin/users with all the roles. */
export function readNewAccount(body = {}, allowedRoles = SIGN_UP_ROLES) {
  const account = {
    username: text(body.username).toLowerCase(),
    firstName: text(body.firstName),
    lastName: text(body.lastName),
    email: text(body.email).toLowerCase(),
    password: typeof body.password === 'string' ? body.password : '',
    role: body.role,
  };
  check({
    username: USERNAME.test(account.username)
      ? undefined
      : 'Username: 3 to 30 letters without accents, digits, or . _ -',
    ...profileErrors(account),
    password: password(account.password),
    role: allowedRoles.includes(account.role) ? undefined : 'This role cannot be chosen',
  });
  return account;
}

export function readRole(body = {}) {
  check({ role: ROLES.includes(body.role) ? undefined : 'Unknown role' });
  return body.role;
}

export function readEnabled(body = {}) {
  check({ enabled: typeof body.enabled === 'boolean' ? undefined : 'enabled must be true or false' });
  return body.enabled;
}

function profileErrors(value) {
  return {
    firstName: name(value.firstName, 'First name'),
    lastName: name(value.lastName, 'Last name'),
    email: email(value.email),
  };
}
