import {
  ActivatedRouteSnapshot,
  CanActivateFn,
  Router,
  RouterStateSnapshot,
} from '@angular/router';
import { inject } from '@angular/core';
import { AuthGuardData, createAuthGuard } from 'keycloak-angular';
import { Role } from './roles';

/**
 * Protects a route.
 *
 * 1. Not logged in  -> sends the user to the Keycloak login page.
 * 2. Logged in, but the route has `data: { roles: [...] }` and the user has none of them
 *    -> shows the /forbidden page.
 * 3. Otherwise -> the page opens.
 *
 * Example (in your feature routes file):
 *   { path: 'my-offers', component: MyOffers, canActivate: [authGuard],
 *     data: { roles: [Role.RECRUTEUR] } }
 *
 * Note: this only hides pages. The real security is in the gateway and in each service,
 * which check the token again.
 */
const isAccessAllowed = async (
  route: ActivatedRouteSnapshot,
  state: RouterStateSnapshot,
  authData: AuthGuardData,
) => {
  // inject() must be called before any `await`, so we take the Router first.
  const router = inject(Router);
  const { authenticated, grantedRoles, keycloak } = authData;

  if (!authenticated) {
    await keycloak.login({ redirectUri: window.location.origin + state.url });
    return false;
  }

  const requiredRoles = (route.data['roles'] as Role[] | undefined) ?? [];
  if (requiredRoles.length === 0) return true;

  const userRoles = grantedRoles.realmRoles;
  const allowed = requiredRoles.some((role) => userRoles.includes(role));
  return allowed ? true : router.parseUrl('/forbidden');
};

export const authGuard = createAuthGuard<CanActivateFn>(isAccessAllowed);
