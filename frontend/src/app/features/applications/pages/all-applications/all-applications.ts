import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { MatTableModule } from '@angular/material/table';
import { MatTooltipModule } from '@angular/material/tooltip';
import { MatDialog } from '@angular/material/dialog';
import { NotificationService } from '@shared/services/notification.service';
import { EmptyState, LoadingState, PageHeader, StatusBadge } from '@shared/ui';
import { Application, ApplicationStatus, candidateLabel, isFinal } from '../../models/application.model';
import { CommentDialog, CommentDialogData } from '../../components/comment-dialog/comment-dialog';
import { ApplicationsApi } from '../../services/applications.api';
import { OfferTitles } from '../../services/offer-titles';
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
    MatButtonToggleModule,
    MatCardModule,
    MatIconModule,
    MatTableModule,
    MatTooltipModule,
    PageHeader,
    EmptyState,
    LoadingState,
    StatusBadge,
    OfferTitle,
  ],
  templateUrl: './all-applications.html',
  styleUrls: ['./all-applications.scss', '../../applications.shared.scss'],
})
export class AllApplications implements OnInit {
  private readonly api = inject(ApplicationsApi);
  private readonly titles = inject(OfferTitles);
  private readonly dialog = inject(MatDialog);
  private readonly notify = inject(NotificationService);

  /** null = every status, 'WARNED' = only the applications with a warning */
  protected readonly filter = signal<ApplicationStatus | 'WARNED' | null>(null);
  protected readonly filters: { value: ApplicationStatus | 'WARNED' | null; label: string }[] = [
    { value: null, label: 'All' },
    { value: 'WARNED', label: 'Warned' },
    { value: 'SUBMITTED', label: 'Submitted' },
    { value: 'UNDER_REVIEW', label: 'Under review' },
    { value: 'SHORTLISTED', label: 'Shortlisted' },
    { value: 'INTERVIEWING', label: 'Interviewing' },
    { value: 'ACCEPTED', label: 'Accepted' },
    { value: 'REJECTED', label: 'Rejected' },
    { value: 'WITHDRAWN', label: 'Withdrawn' },
  ];

  protected readonly loading = signal(false);
  protected readonly failed = signal(false);
  protected readonly applications = signal<Application[]>([]);
  protected readonly count = computed(() => this.applications().length);
  protected readonly isFinal = isFinal;

  protected readonly columns = ['candidate', 'jobOffer', 'status', 'appliedAt', 'actions'];
  protected readonly candidateLabel = candidateLabel;

  ngOnInit(): void {
    this.load();
  }

  setFilter(value: ApplicationStatus | 'WARNED' | null): void {
    this.filter.set(value);
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.failed.set(false);
    const filter = this.filter();
    this.api.all(filter === 'WARNED' ? null : filter).subscribe({
      next: (list) => {
        this.titles.load(list.map((a) => a.jobOfferId));
        this.applications.set(filter === 'WARNED' ? list.filter((a) => a.warned) : list);
        this.loading.set(false);
      },
      error: () => {
        this.failed.set(true);
        this.loading.set(false);
      },
    });
  }

  warn(application: Application): void {
    this.dialog
      .open<CommentDialog, CommentDialogData, string>(CommentDialog, {
        data: {
          title: 'Put a warning on this application?',
          message:
            'The recruiter will no longer see it. The candidate will see your reason and can correct it (this lifts the warning) or delete it.',
          confirmText: 'Put a warning',
          label: 'Reason (shown to the candidate)',
          required: true,
          danger: true,
        },
        width: '480px',
      })
      .afterClosed()
      .subscribe((reason) => {
        if (!reason) return;
        this.api.warn(application.id, reason).subscribe(() => {
          this.notify.success('Warning sent to the candidate');
          this.load();
        });
      });
  }

  liftWarning(application: Application): void {
    this.api.liftWarning(application.id).subscribe(() => {
      this.notify.success('Warning lifted');
      this.load();
    });
  }
}
