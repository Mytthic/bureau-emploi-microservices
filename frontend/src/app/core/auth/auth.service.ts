import { Injectable, computed, inject, signal } from '@angular/core';
import Keycloak from 'keycloak-js';
import { ALL_ROLES, Role } from './roles';

/**
 * Small wrapper around Keycloak so components never talk to keycloak-js directly.
 *
 * Usage in a component:
 *   private auth = inject(AuthService);
 *   auth.username()            // 'ahmed'
 *   auth.hasRole(Role.ADMIN)   // true / false
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly keycloak = inject(Keycloak);

  /** Login and logout reload the page, so reading the token once is enough. */
  private readonly token = signal(this.keycloak.tokenParsed);

  readonly isLoggedIn = computed(() => !!this.keycloak.authenticated && !!this.token());

  /** Keycloak id of the user (the `sub` claim). Useful for "my ..." endpoints. */
  readonly userId = computed(() => this.token()?.sub ?? null);

  readonly username = computed(() => (this.token()?.['preferred_username'] as string) ?? '');

  readonly fullName = computed(() => {
    const t = this.token();
    const name = [t?.['given_name'], t?.['family_name']].filter(Boolean).join(' ');
    return name || this.username();
  });

  readonly email = computed(() => (this.token()?.['email'] as string) ?? '');

  /** Only our 5 business roles (Keycloak also adds technical roles like `offline_access`). */
  readonly roles = computed<Role[]>(() => {
    const realmRoles = this.token()?.realm_access?.roles ?? [];
    return ALL_ROLES.filter((role) => realmRoles.includes(role));
  });

  hasRole(role: Role): boolean {
    return this.roles().includes(role);
  }

  /** True if the user has at least one of the roles. An empty list means "any logged-in user". */
  hasAnyRole(roles: readonly Role[] | undefined): boolean {
    if (!roles || roles.length === 0) return this.isLoggedIn();
    return roles.some((role) => this.hasRole(role));
  }

  /** Opens the Keycloak login page, then comes back to `redirectPath` (default: current page). */
  login(redirectPath?: string): Promise<void> {
    const redirectUri = redirectPath ? window.location.origin + redirectPath : window.location.href;
    return this.keycloak.login({ redirectUri });
  }

  /** Opens the Keycloak sign-up page (new users get the CANDIDAT role by default). */
  register(): Promise<void> {
    return this.keycloak.register({ redirectUri: window.location.origin });
  }

  logout(): Promise<void> {
    return this.keycloak.logout({ redirectUri: window.location.origin });
  }

  /** Link to the Keycloak page where the user edits their password, name and email. */
  accountUrl(): string {
    return this.keycloak.createAccountUrl();
  }
}
