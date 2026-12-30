import { Component, OnInit, computed, inject, input } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { forkJoin } from 'rxjs';
import { NotificationService } from '@shared/services/notification.service';
import { EmptyState, PageHeader, StatusBadge } from '@shared/ui';
import {
  ACTION_TYPE_LABELS,
  COMPLAINT_TYPE_LABELS,
  Complaint,
  MediationAction,
  MediationActionCreate,
  toOptions,
} from '../../models/complaint.model';
import { AgentSession } from '../../services/agent-session';
import { Loader } from '../../services/loader';
import { ReputationApi } from '../../services/reputation.api';
import { CandidateName, CompanyName, FormDialogService, LoadArea } from '../../ui';

interface ComplaintFile {
  complaint: Complaint;
  actions: MediationAction[];
}

/**
 * One complaint and its mediation log: /reputation/complaints/<id>.
 *   OPEN -> first action -> IN_MEDIATION -> RESOLVED or ESCALATED (final).
 */
@Component({
  selector: 'app-complaint-detail',
  imports: [
    DatePipe,
    RouterLink,
    MatButtonModule,
    MatCardModule,
    MatIconModule,
    PageHeader,
    EmptyState,
    StatusBadge,
    LoadArea,
    CandidateName,
    CompanyName,
  ],
  templateUrl: './complaint-detail.html',
  styleUrls: ['../../reputation.scss', './complaint-detail.scss'],
})
export class ComplaintDetail implements OnInit {
  private readonly api = inject(ReputationApi);
  private readonly session = inject(AgentSession);
  private readonly forms = inject(FormDialogService);
  private readonly notify = inject(NotificationService);

  /** From the URL (complaints/:id). */
  readonly id = input.required<string>();

  protected readonly typeLabels = COMPLAINT_TYPE_LABELS;
  protected readonly actionLabels = ACTION_TYPE_LABELS;

  protected readonly file = new Loader<ComplaintFile | null>(null);

  protected readonly canWork = computed(() => {
    const complaint = this.file.data()?.complaint;
    return !!complaint && !complaint.closedAt && this.session.isInCharge(complaint);
  });

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.file.load(
      forkJoin({
        complaint: this.api.complaint(this.id()),
        actions: this.api.complaintActions(this.id()),
      }),
    );
  }

  protected addAction(): void {
    this.forms
      .open({
        title: 'Add a mediation action',
        message: 'The log cannot be changed later.',
        fields: [
          {
            key: 'actionType',
            label: 'Action',
            type: 'select',
            required: true,
            options: toOptions(ACTION_TYPE_LABELS),
          },
          {
            key: 'description',
            label: 'What did you do?',
            type: 'textarea',
            required: true,
            maxLength: 4000,
          },
          { key: 'outcome', label: 'Result (optional)', type: 'textarea', maxLength: 2000 },
        ],
        confirmText: 'Add',
        submit: (v) =>
          this.api.addComplaintAction(this.id(), v as unknown as MediationActionCreate),
      })
      .subscribe(() => this.done('Action added'));
  }

  protected resolve(): void {
    this.forms
      .open({
        title: 'Resolve this complaint?',
        message: 'The complaint will be closed. This is final. The candidate reads your text.',
        fields: [
          {
            key: 'resolution',
            label: 'How was it solved?',
            type: 'textarea',
            required: true,
            maxLength: 4000,
          },
        ],
        confirmText: 'Resolve',
        submit: (v) => this.api.resolveComplaint(this.id(), v['resolution'] as string),
      })
      .subscribe(() => this.done('Complaint resolved'));
  }

  protected escalate(): void {
    this.forms
      .open({
        title: 'Escalate this complaint?',
        message:
          'The case goes to a competent authority and is closed here. This is final. The candidate reads your reason.',
        fields: [
          {
            key: 'escalatedTo',
            label: 'Authority',
            type: 'text',
            required: true,
            maxLength: 255,
            hint: 'Example: Labour inspectorate',
          },
          { key: 'reason', label: 'Reason', type: 'textarea', required: true, maxLength: 4000 },
        ],
        confirmText: 'Escalate',
        danger: true,
        submit: (v) =>
          this.api.escalateComplaint(this.id(), v['escalatedTo'] as string, v['reason'] as string),
      })
      .subscribe(() => this.done('Complaint escalated'));
  }

  private done(message: string): void {
    this.notify.success(message);
    this.load();
  }
}
