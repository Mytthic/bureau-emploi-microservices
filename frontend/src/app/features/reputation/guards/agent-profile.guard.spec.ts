import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, RouterStateSnapshot, UrlTree } from '@angular/router';
import { Observable, firstValueFrom, of, throwError } from 'rxjs';
import { AuthService } from '@core/auth/auth.service';
import { Role } from '@core/auth/roles';
import { Agent } from '../models/agent.model';
import { ReputationApi } from '../services/reputation.api';
import { agentProfileGuard } from './agent-profile.guard';

describe('agentProfileGuard', () => {
  const nadia: Agent = {
    id: 'agent-1',
    keycloakUserId: 'nadia-id',
    firstName: 'Nadia',
    lastName: 'Agent',
    specialty: null,
    active: true,
  accountActive: true,
  openCases: 0,
  };

  /** Runs the guard for a user with this role, and returns true or the page it redirects to. */
  async function run(role: Role, agents: Observable<Agent[]>): Promise<true | string> {
    TestBed.configureTestingModule({
      providers: [
        {
          provide: AuthService,
          useValue: { userId: () => 'nadia-id', hasRole: (r: Role) => r === role },
        },
        { provide: ReputationApi, useValue: { agents: () => agents } },
      ],
    });
    const result = TestBed.runInInjectionContext(() =>
      agentProfileGuard({} as ActivatedRouteSnapshot, {} as RouterStateSnapshot),
    );
    if (result === true) return true;
    const answer = await firstValueFrom(result as Observable<true | UrlTree>);
    return answer === true ? true : answer.toString();
  }

  it('lets an active agent in', async () => {
    expect(await run(Role.AGENT_MEDIATION, of([nadia]))).toBe(true);
  });

  it('sends an agent without a profile to the profile page', async () => {
    expect(await run(Role.AGENT_MEDIATION, of([]))).toBe('/reputation/agent-profile');
  });

  it('sends a deactivated agent to the profile page', async () => {
    const inactive = of([{ ...nadia, active: false }]);
    expect(await run(Role.AGENT_MEDIATION, inactive)).toBe('/reputation/agent-profile');
  });

  it('lets the other roles in, without calling the backend', async () => {
    const failing = throwError(() => new Error('must not be called'));
    expect(await run(Role.ADMIN, failing)).toBe(true);
  });
});
