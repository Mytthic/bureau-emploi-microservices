import { Component, OnInit, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { EmptyState, PageHeader } from '@shared/ui';
import { Agent } from '../../models/agent.model';
import { AgentSession } from '../../services/agent-session';
import { Loader } from '../../services/loader';
import { LoadArea } from '../../ui';

/**
 * AGENT_MEDIATION without an active profile arrives here (see agentProfileGuard):
 * either to go and create it in "My profile" the first time, or because the admin deactivated it.
 */
@Component({
  selector: 'app-agent-profile',
  imports: [RouterLink, MatButtonModule, PageHeader, EmptyState, LoadArea],
  template: `
    <app-page-header title="My agent profile" icon="badge" />
    <app-load-area [loader]="loader" (retry)="load()" />
    @if (!loader.ready()) {
      <!-- the load area shows the spinner or the error -->
    } @else if (session.profile(); as agent) {
      @if (agent.active) {
        <app-empty-state
          icon="verified_user"
          [title]="agent.firstName + ' ' + agent.lastName"
          [message]="agent.specialty ?? 'Your profile is active.'"
        />
      } @else {
        <app-empty-state
          icon="block"
          title="Your profile is deactivated"
          message="Ask an administrator to activate it again."
        />
      }
    } @else {
      <app-empty-state
        icon="waving_hand"
        title="Welcome! Create your agent profile first"
        message="You need it once, before you can work on reviews and complaints."
      >
        <a matButton="filled" routerLink="/account/profile">Create my profile</a>
      </app-empty-state>
    }
  `,
})
export class AgentProfile implements OnInit {
  protected readonly session = inject(AgentSession);

  protected readonly loader = new Loader<Agent | null>(null);

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.loader.load(this.session.load());
  }
}
