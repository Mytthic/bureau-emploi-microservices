import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { MatTableModule } from '@angular/material/table';
import { MatTooltipModule } from '@angular/material/tooltip';
import { NotificationService } from '@shared/services/notification.service';
import { Loader } from '@features/reputation/services/loader';
import { LoadArea, StatusFilter } from '@features/reputation/ui';
import { EmptyState, PageHeader, StatusBadge } from '@shared/ui';
import { Application, candidateLabel, isFinal } from '../../models/application.model';
import { ApplicationsApi } from '../../services/applications.api';
import { OfferTitles } from '../../services/offer-titles';
import { WarningDialog } from '../../services/warning-dialog';
import { OfferTitle } from '../../components/offer-title/offer-title';

/**
 * ADMIN: /applications/all
 * Supervision of every application: filter by status (or only the warned ones), open the details,
 * put a warning (the recruiter no longer sees it) or lift it. The admin does not delete applications.
 * (The ADMIN does not take recruitment decisions: that is the recruiter's job.)
 */
@Component({
  selector: 'app-all-applications',
  imports: [
    DatePipe,
    RouterLink,
    MatButtonModule,
    MatCardModule,
    MatIconModule,
    MatTableModule,
    MatTooltipModule,
    PageHeader,
    EmptyState,
    LoadArea,
    StatusFilter,
    StatusBadge,
    OfferTitle,
  ],
  templateUrl: './all-applications.html',
  styleUrls: ['./all-applications.scss', '../../applications.shared.scss'],
})
export class AllApplications implements OnInit {
  private readonly api = inject(ApplicationsApi);
  private readonly titles = inject(OfferTitles);
  private readonly warnings = inject(WarningDialog);
  private readonly notify = inject(NotificationService);

  protected readonly applications = new Loader<Application[]>([]);

  /** '' = every status, 'WARNED' = only the applications with a warning */
  protected readonly filter = signal('');
  protected readonly filters = computed(() =>
    [
      { value: '', label: 'All' },
      { value: 'WARNED', label: 'Warned' },
      { value: 'SUBMITTED', label: 'Submitted' },
      { value: 'UNDER_REVIEW', label: 'Under review' },
      { value: 'SHORTLISTED', label: 'Shortlisted' },
      { value: 'INTERVIEWING', label: 'Interviewing' },
      { value: 'ACCEPTED', label: 'Accepted' },
      { value: 'REJECTED', label: 'Rejected' },
      { value: 'WITHDRAWN', label: 'Withdrawn' },
    ].map((f) => ({ ...f, count: this.matching(f.value).length })),
  );
  protected readonly shown = computed(() => this.matching(this.filter()));
  protected readonly isFinal = isFinal;

  protected readonly columns = ['candidate', 'jobOffer', 'status', 'appliedAt', 'actions'];
  protected readonly candidateLabel = candidateLabel;

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.applications.load(this.api.all(), (list) => this.titles.load(list.map((a) => a.jobOfferId)));
  }

  private matching(filter: string): Application[] {
    const all = this.applications.data();
    if (!filter) return all;
    return all.filter((a) => (filter === 'WARNED' ? a.warned : a.status === filter));
  }

  warn(application: Application): void {
    this.warnings.warn(application).subscribe(() => this.load());
  }

  liftWarning(application: Application): void {
    this.api.liftWarning(application.id).subscribe(() => {
      this.notify.success('Warning lifted');
      this.load();
    });
  }
}
