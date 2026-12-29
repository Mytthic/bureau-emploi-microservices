import { Component, OnInit, inject } from '@angular/core';
import { Router } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { NotificationService } from '@shared/services/notification.service';
import { EmptyState, PageHeader } from '@shared/ui';
import { Agent, AgentCreate } from '../../models/agent.model';
import { AgentSession } from '../../services/agent-session';
import { Loader } from '../../services/loader';
import { ReputationApi } from '../../services/reputation.api';
import { FormDialogService, LoadArea } from '../../ui';

/**
 * AGENT_MEDIATION without an active profile arrives here (see agentProfileGuard):
 * either to create the profile the first time, or because the admin deactivated it.
 */
@Component({
  selector: 'app-agent-profile',
  imports: [MatButtonModule, PageHeader, EmptyState, LoadArea],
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
        <button matButton="filled" (click)="create()">Create my profile</button>
      </app-empty-state>
    }
  `,
})
export class AgentProfile implements OnInit {
  private readonly api = inject(ReputationApi);
  private readonly forms = inject(FormDialogService);
  private readonly notify = inject(NotificationService);
  private readonly router = inject(Router);
  protected readonly session = inject(AgentSession);

  protected readonly loader = new Loader<Agent | null>(null);

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.loader.load(this.session.load());
  }

  protected create(): void {
    this.forms
      .open<Agent>({
        title: 'Create my profile',
        fields: [
          { key: 'firstName', label: 'First name', type: 'text', required: true, maxLength: 100 },
          { key: 'lastName', label: 'Last name', type: 'text', required: true, maxLength: 100 },
          {
            key: 'specialty',
            label: 'Specialty (optional)',
            type: 'text',
            maxLength: 150,
            hint: 'Example: working conditions',
          },
        ],
        confirmText: 'Create',
        submit: (v) => this.api.createMyAgentProfile(v as unknown as AgentCreate),
      })
      .subscribe((agent) => {
        this.session.profile.set(agent);
        this.notify.success('Profile created');
        this.router.navigateByUrl('/reputation');
      });
  }
}
