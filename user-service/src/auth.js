import { createRemoteJWKSet, errors, jwtVerify } from 'jose';
import { ApiError } from './errors.js';

/** Returns a function that checks a Keycloak token (signature, issuer, date) and gives its content. */
export function keycloakVerifier(issuer) {
  const keys = createRemoteJWKSet(new URL(`${issuer}/protocol/openid-connect/certs`));
  return async (token) => (await jwtVerify(token, keys, { issuer })).payload;
}

/** Express middleware: 401 without a valid token, otherwise the user is in req.user. */
export function authenticated(verify) {
  return async (req, res, next) => {
    const token = req.headers.authorization?.match(/^Bearer (.+)$/i)?.[1];
    if (!token) throw new ApiError(401, 'Please log in');
    let claims;
    try {
      claims = await verify(token);
    } catch (error) {
      if (error instanceof errors.JOSEError) throw new ApiError(401, 'The token is not valid');
      throw new ApiError(503, 'Keycloak is not available');
    }
    req.user = {
      id: claims.sub,
      username: claims.preferred_username,
      roles: claims.realm_access?.roles ?? [],
    };
    next();
  };
}

/** Express middleware, after authenticated(): 403 if the user does not have the role. */
export function hasRole(role) {
  return (req, res, next) => {
    if (!req.user.roles.includes(role)) throw new ApiError(403, 'You do not have the right role');
    next();
  };
}
