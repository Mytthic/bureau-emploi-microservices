import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { catchError, map, of } from 'rxjs';
import { AuthService } from '@core/auth/auth.service';
import { Role } from '@core/auth/roles';
import { AgentSession } from '../services/agent-session';

/**
 * Put it after authGuard on the agent pages: an agent without an active profile is sent to
 * /reputation/agent-profile to create it. The other roles (admin...) are not concerned.
 */
export const agentProfileGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const session = inject(AgentSession);
  const router = inject(Router);

  if (!auth.hasRole(Role.AGENT_MEDIATION)) return true;
  return session.load().pipe(
    map((agent) => (agent?.active ? true : router.parseUrl('/reputation/agent-profile'))),
    catchError(() => of(true)), // backend down: open the page, it shows its own error state
  );
};
