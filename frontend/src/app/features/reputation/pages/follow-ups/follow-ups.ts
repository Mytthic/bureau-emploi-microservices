import { Component, OnInit, computed, inject, input, linkedSignal } from '@angular/core';
import { DatePipe, formatDate } from '@angular/common';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { AuthService } from '@core/auth/auth.service';
import { Role } from '@core/auth/roles';
import { NotificationService } from '@shared/services/notification.service';
import { EmptyState, PageHeader, StatusBadge } from '@shared/ui';
import { FollowUp, followUpStatus } from '../../models/follow-up.model';
import { AgentSession } from '../../services/agent-session';
import { ALL, matches, withCounts } from '../../services/filters';
import { Loader } from '../../services/loader';
import { ReputationApi } from '../../services/reputation.api';
import { CandidateName, CompanyName, FormDialogService, LoadArea, StatusFilter } from '../../ui';

/**
 * AGENT_MEDIATION: the people followed after being hired. ADMIN: read only.
 * A follow-up opens by itself when a company accepts an application (RabbitMQ event of MS3).
 *   PENDING_CONFIRMATION -> "Did not start" -> CLOSED
 *   PENDING_CONFIRMATION -> "Confirm the hire" -> ACTIVE -> "Close" -> CLOSED
 */
@Component({
  selector: 'app-follow-ups',
  imports: [
    DatePipe,
    MatButtonModule,
    MatCardModule,
    PageHeader,
    EmptyState,
    StatusBadge,
    LoadArea,
    CandidateName,
    CompanyName,
    StatusFilter,
  ],
  templateUrl: './follow-ups.html',
  styleUrl: '../../reputation.scss',
})
export class FollowUps implements OnInit {
  private readonly api = inject(ReputationApi);
  private readonly forms = inject(FormDialogService);
  private readonly notify = inject(NotificationService);
  private readonly session = inject(AgentSession);

  /** From the URL (?filter=ACTIVE), used by the dashboard cards. */
  readonly filter = input<string>();
  protected readonly selected = linkedSignal(() => this.filter() ?? ALL);

  protected readonly isAgent = inject(AuthService).hasRole(Role.AGENT_MEDIATION);
  protected readonly statusOf = followUpStatus;
  protected readonly followUps = new Loader<FollowUp[]>([]);

  protected readonly visible = computed(() =>
    this.followUps.data().filter((item) => matches(this.selected(), item.status)),
  );
  protected readonly options = computed(() =>
    withCounts(
      [
        [ALL, 'All'],
        ['PENDING_CONFIRMATION', 'To confirm'],
        ['ACTIVE', 'Active'],
        ['CLOSED', 'Closed'],
      ],
      this.followUps.data(),
    ),
  );

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.followUps.load(this.api.followUps());
  }

  /** A follow-up created by an event has no agent: the first one who confirms takes it. */
  protected canWork(item: FollowUp): boolean {
    return this.isAgent && (!item.agentId || this.session.isInCharge(item));
  }

  protected confirmHire(item: FollowUp): void {
    this.forms
      .open({
        title: 'Confirm the hire?',
        message: 'An accepted application is not a proof. Check that the person really started.',
        fields: [{ key: 'notes', label: 'Notes (optional)', type: 'textarea', maxLength: 2000 }],
        confirmText: 'Confirm the hire',
        submit: (v) => this.api.confirmHire(item.id, v['notes'] as string | undefined),
      })
      .subscribe(() => this.done('Hire confirmed, the follow-up is active'));
  }

  protected notStarted(item: FollowUp): void {
    this.forms
      .open({
        title: 'This person did not start?',
        message: 'The follow-up is closed because the person never came to work. This is final.',
        fields: [{ key: 'notes', label: 'Notes (optional)', type: 'textarea', maxLength: 2000 }],
        confirmText: 'Did not start',
        danger: true,
        submit: (v) => this.api.notStarted(item.id, v['notes'] as string | undefined),
      })
      .subscribe(() => this.done('Follow-up closed: the person did not start'));
  }

  protected close(item: FollowUp): void {
    this.forms
      .open({
        title: 'Close this follow-up?',
        message: 'This is final.',
        fields: [{ key: 'notes', label: 'Notes (optional)', type: 'textarea', maxLength: 2000 }],
        confirmText: 'Close the follow-up',
        submit: (v) => this.api.closeFollowUp(item.id, v['notes'] as string | undefined),
      })
      .subscribe(() => this.done('Follow-up closed'));
  }

  /** The backend starts each note with its date: "[2026-12-07T20:04:44] text". */
  protected readableNotes(notes: string): string {
    return notes.replace(
      /^\[(\d{4}-\d\d-\d\dT\d\d:\d\d(?::\d\d)?)\]/gm,
      (_, date: string) => formatDate(date, 'MMM d, y, h:mm a', 'en-US') + ':',
    );
  }

  private done(message: string): void {
    this.notify.success(message);
    this.load();
  }
}
