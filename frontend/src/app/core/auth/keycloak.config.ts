import {
  createInterceptorCondition,
  INCLUDE_BEARER_TOKEN_INTERCEPTOR_CONFIG,
  IncludeBearerTokenCondition,
  provideKeycloak,
  withAutoRefreshToken,
  AutoRefreshTokenService,
  UserActivityService,
} from 'keycloak-angular';
import { environment } from '@env';

/** Escapes a URL so it can be used inside a regular expression. */
const escapeRegex = (text: string) => text.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');

/**
 * The token is added ONLY to calls that go to the gateway (http://localhost:8080/api/...).
 * This way we never send the token to another website by mistake.
 */
const gatewayCondition = createInterceptorCondition<IncludeBearerTokenCondition>({
  urlPattern: new RegExp(`^${escapeRegex(environment.apiUrl)}/api(/.*)?$`, 'i'),
  bearerPrefix: 'Bearer',
});

/**
 * Starts Keycloak before the app is displayed.
 *
 * - `check-sso`: if the user already has a Keycloak session we get it, otherwise the app
 *   still opens (as a visitor) and they can click "Log in".
 * - `pkceMethod: 'S256'`: required by the `frontend` client (public client + PKCE).
 * - `checkLoginIframe: false`: avoids a hidden iframe that modern browsers often block.
 * - `withAutoRefreshToken`: refreshes the token before it expires, and logs out after
 *   30 minutes without any activity.
 */
export function provideKeycloakAngular() {
  return [
    provideKeycloak({
      config: environment.keycloak,
      initOptions: {
        onLoad: 'check-sso',
        pkceMethod: 'S256',
        checkLoginIframe: false,
      },
      features: [
        withAutoRefreshToken({
          onInactivityTimeout: 'logout',
          sessionTimeout: 30 * 60 * 1000,
        }),
      ],
      providers: [AutoRefreshTokenService, UserActivityService],
    }),
    { provide: INCLUDE_BEARER_TOKEN_INTERCEPTOR_CONFIG, useValue: [gatewayCondition] },
  ];
}
