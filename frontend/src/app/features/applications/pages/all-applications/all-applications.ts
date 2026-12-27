import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { MatTableModule } from '@angular/material/table';
import { MatTooltipModule } from '@angular/material/tooltip';
import { ConfirmService } from '@shared/services/confirm.service';
import { NotificationService } from '@shared/services/notification.service';
import { EmptyState, LoadingState, PageHeader, StatusBadge } from '@shared/ui';
import { Application, ApplicationStatus, candidateLabel } from '../../models/application.model';
import { ApplicationsApi } from '../../services/applications.api';

/**
 * ADMIN: /applications/all
 * Supervision of every application: filter by status, open the details, delete.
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
  ],
  templateUrl: './all-applications.html',
  styleUrl: './all-applications.scss',
})
export class AllApplications implements OnInit {
  private readonly api = inject(ApplicationsApi);
  private readonly confirm = inject(ConfirmService);
  private readonly notify = inject(NotificationService);

  /** null = every status */
  protected readonly filter = signal<ApplicationStatus | null>(null);
  protected readonly filters: { value: ApplicationStatus | null; label: string }[] = [
    { value: null, label: 'All' },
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

  protected readonly columns = ['candidate', 'jobOffer', 'status', 'appliedAt', 'actions'];
  protected readonly candidateLabel = candidateLabel;

  ngOnInit(): void {
    this.load();
  }

  setFilter(value: ApplicationStatus | null): void {
    this.filter.set(value);
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.failed.set(false);
    this.api.all(this.filter()).subscribe({
      next: (list) => {
        this.applications.set(list);
        this.loading.set(false);
      },
      error: () => {
        this.failed.set(true);
        this.loading.set(false);
      },
    });
  }

  remove(application: Application): void {
    this.confirm
      .ask({
        title: 'Delete this application?',
        message:
          'The application, its history, its interviews and its evaluations will be deleted for good. ' +
          'To keep a trace, the candidate should withdraw it instead.',
        confirmText: 'Delete',
        danger: true,
      })
      .subscribe((yes) => {
        if (!yes) return;
        this.api.delete(application.id).subscribe(() => {
          this.notify.success('Application deleted');
          this.load();
        });
      });
  }
}
