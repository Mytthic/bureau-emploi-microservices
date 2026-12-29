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
import { LoadArea } from '../../ui';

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
  private readonly notify = inject(NotificationService);

  protected readonly agents = new Loader<Agent[]>([]);
  protected readonly columns = ['name', 'specialty', 'status', 'actions'];

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.agents.load(this.api.agents());
  }

  protected deactivate(agent: Agent): void {
    this.confirm
      .ask({
        title: `Deactivate ${agent.firstName} ${agent.lastName}?`,
        message: 'This agent cannot work on any case until you activate the profile again.',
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
