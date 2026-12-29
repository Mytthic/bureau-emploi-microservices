import { Injectable, computed, inject } from '@angular/core';
import { AuthService } from '@core/auth/auth.service';

/**
 * "Which candidate / which company am I?"
 *
 * MS5 stores a candidateId (MS1) and a recruiterId (MS2). While MS1 and MS2 are not ready, the
 * backend uses the Keycloak id for both (see LocalIdentityLookup.java), so we do the same here.
 *
 * TODO integration: read these ids from MS1 and MS2. Only this file has to change.
 */
@Injectable({ providedIn: 'root' })
export class MyIdentity {
  private readonly auth = inject(AuthService);

  readonly candidateId = computed(() => this.auth.userId() ?? '');
  readonly companyId = computed(() => this.auth.userId() ?? '');
}
