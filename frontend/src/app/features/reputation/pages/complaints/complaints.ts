import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatTableModule } from '@angular/material/table';
import { AuthService } from '@core/auth/auth.service';
import { Role } from '@core/auth/roles';
import { EmptyState, PageHeader, StatusBadge } from '@shared/ui';
import { COMPLAINT_TYPE_LABELS, Complaint } from '../../models/complaint.model';
import { ALL, matches, withCounts } from '../../services/filters';
import { Loader } from '../../services/loader';
import { ReputationApi } from '../../services/reputation.api';
import { LoadArea, StatusFilter } from '../../ui';

/** AGENT_MEDIATION: my complaints. ADMIN: all the complaints (read only). */
@Component({
  selector: 'app-complaints',
  imports: [
    DatePipe,
    RouterLink,
    MatButtonModule,
    MatCardModule,
    MatTableModule,
    PageHeader,
    EmptyState,
    StatusBadge,
    LoadArea,
    StatusFilter,
  ],
  templateUrl: './complaints.html',
})
export class Complaints implements OnInit {
  private readonly api = inject(ReputationApi);

  protected readonly isAdmin = inject(AuthService).hasRole(Role.ADMIN);
  protected readonly columns = this.isAdmin
    ? ['subject', 'type', 'agent', 'status', 'openedAt', 'open']
    : ['subject', 'type', 'status', 'openedAt', 'open'];

  protected readonly complaints = new Loader<Complaint[]>([]);
  protected readonly filter = signal(ALL);

  protected readonly visible = computed(() =>
    this.complaints.data().filter((complaint) => matches(this.filter(), complaint.status)),
  );
  protected readonly options = computed(() =>
    withCounts(
      [
        [ALL, 'All'],
        ['OPEN', 'Open'],
        ['IN_MEDIATION', 'In mediation'],
        ['RESOLVED', 'Resolved'],
        ['ESCALATED', 'Escalated'],
      ],
      this.complaints.data(),
    ),
  );

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.complaints.load(this.api.complaints());
  }

  protected label(complaint: Complaint): string {
    return COMPLAINT_TYPE_LABELS[complaint.type];
  }
}
