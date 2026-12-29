import { Component, OnInit, computed, inject, input, linkedSignal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { Router, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { AuthService } from '@core/auth/auth.service';
import { Role } from '@core/auth/roles';
import { NotificationService } from '@shared/services/notification.service';
import { EmptyState, PageHeader, StatusBadge } from '@shared/ui';
import {
  COMPLAINT_TYPE_LABELS,
  Complaint,
  ComplaintRequest,
  ComplaintType,
  toOptions,
} from '../../models/complaint.model';
import { AgentSession } from '../../services/agent-session';
import { ALL, matches, withCounts } from '../../services/filters';
import { Loader } from '../../services/loader';
import { ReputationApi } from '../../services/reputation.api';
import { CandidateName, CompanyName, FormDialogService, LoadArea, StatusFilter } from '../../ui';

/**
 * AGENT_MEDIATION: the requests of the candidates.
 *   SUBMITTED -> "Take this request" -> UNDER_REVIEW -> accept (opens a complaint) or refuse.
 * Only the agent who took the request can decide. ADMIN: read only.
 */
@Component({
  selector: 'app-complaint-requests',
  imports: [
    DatePipe,
    RouterLink,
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
  templateUrl: './complaint-requests.html',
  styleUrl: '../../reputation.scss',
})
export class ComplaintRequests implements OnInit {
  private readonly api = inject(ReputationApi);
  private readonly auth = inject(AuthService);
  private readonly forms = inject(FormDialogService);
  private readonly notify = inject(NotificationService);
  private readonly router = inject(Router);
  protected readonly session = inject(AgentSession);

  /** From the URL (?filter=SUBMITTED), used by the dashboard cards. */
  readonly filter = input<string>();
  protected readonly selected = linkedSignal(() => this.filter() ?? ALL);

  protected readonly isAgent = this.auth.hasRole(Role.AGENT_MEDIATION);
  protected readonly isAdmin = this.auth.hasRole(Role.ADMIN);
  protected readonly requests = new Loader<ComplaintRequest[]>([]);

  protected readonly visible = computed(() =>
    this.requests.data().filter((request) => matches(this.selected(), request.status)),
  );
  protected readonly options = computed(() =>
    withCounts(
      [
        [ALL, 'All'],
        ['SUBMITTED', 'New'],
        ['UNDER_REVIEW', 'Under review'],
        ['APPROVED', 'Approved'],
        ['REJECTED', 'Rejected'],
      ],
      this.requests.data(),
    ),
  );

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.requests.load(this.api.allComplaintRequests());
  }

  protected take(request: ComplaintRequest): void {
    this.api.takeComplaintRequest(request.id).subscribe({
      next: () => {
        this.notify.success('You are now in charge of this request');
        this.selected.set('UNDER_REVIEW');
        this.load();
      },
      error: () => this.load(), // maybe another agent took it first
    });
  }

  protected accept(request: ComplaintRequest): void {
    this.forms
      .open<Complaint>({
        title: 'Accept this request?',
        message: 'This opens an official complaint, and you are in charge of the mediation.',
        fields: [
          {
            key: 'type',
            label: 'Kind of problem',
            type: 'select',
            required: true,
            options: toOptions(COMPLAINT_TYPE_LABELS),
          },
        ],
        confirmText: 'Open the complaint',
        submit: (v) => this.api.approveComplaintRequest(request.id, v['type'] as ComplaintType),
      })
      .subscribe((complaint) => {
        this.notify.success('Complaint opened');
        this.router.navigate(['/reputation/complaints', complaint.id]);
      });
  }

  protected refuse(request: ComplaintRequest): void {
    this.forms
      .open({
        title: 'Refuse this request?',
        message: 'The candidate reads your reason and can send a new request.',
        fields: [
          { key: 'reason', label: 'Reason', type: 'textarea', required: true, maxLength: 1000 },
        ],
        confirmText: 'Refuse',
        danger: true,
        submit: (v) => this.api.rejectComplaintRequest(request.id, v['reason'] as string),
      })
      .subscribe(() => {
        this.notify.success('Request refused');
        this.load();
      });
  }
}
