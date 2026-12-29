import { Component, OnInit, inject } from '@angular/core';
import { DatePipe } from '@angular/common';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { EmptyState, PageHeader, StatusBadge } from '@shared/ui';
import { ComplaintRequest } from '../../models/complaint.model';
import { ComplaintRequestForm } from '../../services/complaint-request-form';
import { Loader } from '../../services/loader';
import { ReputationApi } from '../../services/reputation.api';
import { CompanyName, LoadArea } from '../../ui';

/** CANDIDAT: my requests for help, and where each case is. */
@Component({
  selector: 'app-my-complaint-requests',
  imports: [
    DatePipe,
    MatButtonModule,
    MatCardModule,
    MatIconModule,
    PageHeader,
    EmptyState,
    StatusBadge,
    LoadArea,
    CompanyName,
  ],
  templateUrl: './my-complaint-requests.html',
  styleUrl: '../../reputation.scss',
})
export class MyComplaintRequests implements OnInit {
  private readonly api = inject(ReputationApi);
  private readonly form = inject(ComplaintRequestForm);

  protected readonly requests = new Loader<ComplaintRequest[]>([]);

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.requests.load(this.api.myComplaintRequests());
  }

  protected create(): void {
    this.form.open().subscribe(() => this.load());
  }

  /** Explains the status in simple words. */
  protected nextStep(request: ComplaintRequest): string {
    switch (request.complaintStatus ?? request.status) {
      case 'SUBMITTED':
        return 'Waiting for a mediation agent to read your request.';
      case 'UNDER_REVIEW':
        return 'A mediation agent is studying your request.';
      case 'REJECTED':
        return 'Your request was refused. You can send a new one with more information.';
      case 'IN_MEDIATION':
        return 'The mediation with the company is in progress.';
      case 'RESOLVED':
        return 'Your case is resolved.';
      case 'ESCALATED':
        return 'Your case was sent to a competent authority.';
      default:
        return 'Accepted: an official complaint is open and the mediation will start.';
    }
  }
}
