import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, map, of, tap } from 'rxjs';
import { AuthService } from '@core/auth/auth.service';
import { Agent, AgentCreate } from '../models/agent.model';
import { ReputationApi } from './reputation.api';

/**
 * The agent profile of the logged-in user.
 * The backend refuses any agent work without an ACTIVE profile, so the agent pages need it.
 */
@Injectable({ providedIn: 'root' })
export class AgentSession {
  private readonly api = inject(ReputationApi);
  private readonly auth = inject(AuthService);

  /** null = the user has no profile (or it is not loaded yet). */
  readonly profile = signal<Agent | null>(null);
  readonly isActive = computed(() => this.profile()?.active === true);

  /**
   * Loads my profile. We look for it in the list of agents because GET /api/agents/me answers
   * 404 when there is no profile, and that would show an error message to a new agent.
   */
  load(): Observable<Agent | null> {
    if (this.isActive()) return of(this.profile());
    return this.api.agents().pipe(
      map((agents) => agents.find((a) => a.keycloakUserId === this.auth.userId()) ?? null),
      tap((agent) => this.profile.set(agent)),
    );
  }

  /** Creates or changes my profile. */
  save(body: AgentCreate, exists: boolean): Observable<Agent> {
    const call = exists
      ? this.api.updateMyAgentProfile(body)
      : this.api.createMyAgentProfile(body);
    return call.pipe(tap((agent) => this.profile.set(agent)));
  }

  /** Is this case handled by me? */
  isInCharge(item: { agentId: string | null }): boolean {
    return !!item.agentId && item.agentId === this.profile()?.id;
  }
}
