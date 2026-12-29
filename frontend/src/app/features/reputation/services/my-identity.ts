import { Injectable, computed, inject } from '@angular/core';
import { AuthService } from '@core/auth/auth.service';

/**
 * "Which candidate / which company am I?"
 *
 * All the services agreed on one rule: the Keycloak id of the user is the candidateId and the
 * recruiterId stored by MS5. These ids are used in the calls, they are never shown on screen.
 */
@Injectable({ providedIn: 'root' })
export class MyIdentity {
  private readonly auth = inject(AuthService);

  readonly candidateId = computed(() => this.auth.userId() ?? '');
  readonly companyId = computed(() => this.auth.userId() ?? '');
}
