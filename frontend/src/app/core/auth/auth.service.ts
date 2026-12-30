import { Injectable, computed, inject, signal } from '@angular/core';
import Keycloak from 'keycloak-js';
import { ALL_ROLES, Role } from './roles';

/** Written in the URL by Keycloak after changePassword(). Read now: keycloak-js cleans the URL later. */
let actionStatus = new URLSearchParams(window.location.hash.slice(1)).get('kc_action_status');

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

  /** Login and logout reload the page, so it is read once, and again in refresh(). */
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

  /** Opens the Keycloak login page (with the username already filled in, if given), then comes back to `redirectPath` (default: current page). */
  login(redirectPath?: string, username?: string): Promise<void> {
    const redirectUri = redirectPath ? window.location.origin + redirectPath : window.location.href;
    return this.keycloak.login({ redirectUri, loginHint: username });
  }

  /** Asks Keycloak for a new token, after the user changed their name or email. */
  async refresh(): Promise<void> {
    await this.keycloak.updateToken(-1);
    this.token.set(this.keycloak.tokenParsed);
  }

  logout(): Promise<void> {
    return this.keycloak.logout({ redirectUri: window.location.origin });
  }

  /**
   * Opens the Keycloak page "Update password", then comes back to the current page.
   * We never see the password: only Keycloak does.
   */
  changePassword(): Promise<void> {
    return this.keycloak.login({
      action: 'UPDATE_PASSWORD',
      redirectUri: window.location.origin + window.location.pathname,
    });
  }

  /** True once, when the user comes back after changing their password. */
  passwordJustChanged(): boolean {
    const changed = actionStatus === 'success';
    actionStatus = null;
    return changed;
  }
}
