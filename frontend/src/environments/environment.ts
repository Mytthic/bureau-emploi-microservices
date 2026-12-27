/**
 * Global settings of the frontend.
 * Everyone uses the same values in dev (see PROJECT_CONTEXT / docker-compose).
 * If a port or URL changes, change it HERE only.
 */
export const environment = {
  /** Name shown in the header and the browser tab. */
  appName: 'Bureau Emploi',

  /** Every backend call goes through the API Gateway, never directly to a service. */
  apiUrl: 'http://localhost:8080',

  /** Keycloak: realm `bureau-emploi`, public client `frontend` (PKCE S256). */
  keycloak: {
    url: 'http://localhost:8180',
    realm: 'bureau-emploi',
    clientId: 'frontend',
  },
};
