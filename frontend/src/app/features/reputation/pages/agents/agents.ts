import { Component, OnInit, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatTableModule } from '@angular/material/table';
import { ConfirmService } from '@shared/services/confirm.service';
import { NotificationService } from '@shared/services/notification.service';
import { EmptyState, PageHeader, StatusBadge } from '@shared/ui';
import { Agent } from '../../models/agent.model';
import { Loader } from '../../services/loader';
import { ReputationApi } from '../../services/reputation.api';
import { FormDialogService, LoadArea } from '../../ui';

/** ADMIN: the mediation agents, to activate or deactivate them. */
@Component({
  selector: 'app-agents',
  imports: [
    MatButtonModule,
    MatCardModule,
    MatTableModule,
    PageHeader,
    EmptyState,
    StatusBadge,
    LoadArea,
  ],
  templateUrl: './agents.html',
})
export class Agents implements OnInit {
  private readonly api = inject(ReputationApi);
  private readonly confirm = inject(ConfirmService);
  private readonly forms = inject(FormDialogService);
  private readonly notify = inject(NotificationService);

  protected readonly agents = new Loader<Agent[]>([]);
  protected readonly columns = ['name', 'specialty', 'openCases', 'status', 'actions'];

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.agents.load(this.api.agents());
  }

  protected statusOf(agent: Agent): string {
    if (!agent.accountActive) return 'ACCOUNT_CLOSED';
    return agent.active ? 'ACTIVE' : 'DEACTIVATED';
  }

  /** Only the agent in charge can work on a case: when they leave, another agent takes all of them. */
  protected transfer(agent: Agent): void {
    const others = this.agents
      .data()
      .filter((other) => other.id !== agent.id && other.active && other.accountActive);
    if (others.length === 0) {
      this.notify.error('There is no other active agent. Create or activate one first.');
      return;
    }
    const cases = agent.openCases === 1 ? 'The open case' : `The ${agent.openCases} open cases`;
    this.forms
      .open({
        title: `Give the cases of ${agent.firstName} ${agent.lastName}`,
        message: `${cases} of this agent will go to the agent you choose, who becomes the one in charge.`,
        fields: [
          {
            key: 'agentId',
            label: 'New agent in charge',
            type: 'select',
            required: true,
            options: others.map((other) => ({
              value: other.id,
              label: `${other.firstName} ${other.lastName}`,
            })),
          },
        ],
        confirmText: 'Give the cases',
        submit: (v) => this.api.transferCases(agent.id, v['agentId'] as string),
      })
      .subscribe(() => {
        this.notify.success('The cases have a new agent');
        this.load();
      });
  }

  protected deactivate(agent: Agent): void {
    this.confirm
      .ask({
        title: `Deactivate ${agent.firstName} ${agent.lastName}?`,
        message:
          'This agent cannot work on any case until you activate the profile again.' +
          (agent.openCases ? ' Then give the open cases to another agent.' : ''),
        confirmText: 'Deactivate',
        danger: true,
      })
      .subscribe((yes) => {
        if (yes) this.setActive(agent, false);
      });
  }

  protected setActive(agent: Agent, active: boolean): void {
    this.api.setAgentActive(agent.id, active).subscribe(() => {
      this.notify.success(active ? 'Agent activated' : 'Agent deactivated');
      this.load();
    });
  }
}
