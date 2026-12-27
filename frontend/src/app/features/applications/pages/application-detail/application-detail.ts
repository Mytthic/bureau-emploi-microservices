import { Component, OnInit, inject, input, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { MatListModule } from '@angular/material/list';
import { AuthService } from '@core/auth/auth.service';
import { Role } from '@core/auth/roles';
import { ConfirmService } from '@shared/services/confirm.service';
import { NotificationService } from '@shared/services/notification.service';
import { EmptyState, LoadingState, PageHeader, StatusBadge } from '@shared/ui';
import {
  Application,
  ApplicationHistory,
  INTERVIEW_MODE_LABELS,
  Interview,
  candidateLabel,
  isFinal,
} from '../../models/application.model';
import { ApplicationsApi } from '../../services/applications.api';

/**
 * /applications/:id (CANDIDAT owner, RECRUTEUR of the offer, ADMIN)
 * One application: its information, its status history and its interviews.
 * The candidate can withdraw it and confirm a planned interview.
 */
@Component({
  selector: 'app-application-detail',
  imports: [
    DatePipe,
    RouterLink,
    MatButtonModule,
    MatCardModule,
    MatIconModule,
    MatListModule,
    PageHeader,
    EmptyState,
    LoadingState,
    StatusBadge,
  ],
  templateUrl: './application-detail.html',
  styleUrl: './application-detail.scss',
})
export class ApplicationDetail implements OnInit {
  /** From the URL /applications/:id (withComponentInputBinding, or read below as fallback). */
  readonly id = input.required<string>();

  private readonly api = inject(ApplicationsApi);
  private readonly confirm = inject(ConfirmService);
  private readonly notify = inject(NotificationService);
  protected readonly auth = inject(AuthService);

  protected readonly isCandidate = this.auth.hasRole(Role.CANDIDAT);

  /** Where "Back" goes: my list for a candidate, the full list for an admin. */
  protected readonly backLink = this.isCandidate
    ? '/applications/mine'
    : this.auth.hasRole(Role.ADMIN)
      ? '/applications/all'
      : '/applications';

  protected readonly loading = signal(true);
  protected readonly failed = signal(false);
  protected readonly application = signal<Application | null>(null);
  protected readonly history = signal<ApplicationHistory[]>([]);
  protected readonly interviews = signal<Interview[]>([]);

  protected readonly isFinal = isFinal;
  protected readonly candidateLabel = candidateLabel;
  protected readonly modeLabels = INTERVIEW_MODE_LABELS;

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.failed.set(false);
    forkJoin({
      application: this.api.one(this.id()),
      history: this.api.history(this.id()),
      interviews: this.api.interviews(this.id()),
    }).subscribe({
      next: ({ application, history, interviews }) => {
        this.application.set(application);
        this.history.set(history);
        this.interviews.set(interviews);
        this.loading.set(false);
      },
      error: () => {
        this.failed.set(true);
        this.loading.set(false);
      },
    });
  }

  /** The logged-in user is the candidate of this application. */
  protected isMine(): boolean {
    return this.isCandidate && this.application()?.candidateId === this.auth.userId();
  }

  withdraw(): void {
    const application = this.application();
    if (!application) return;
    this.confirm
      .ask({
        title: 'Withdraw this application?',
        message: 'The recruiter will no longer process it and planned interviews will be cancelled.',
        confirmText: 'Withdraw',
        danger: true,
      })
      .subscribe((yes) => {
        if (!yes) return;
        this.api.withdraw(application.id).subscribe(() => {
          this.notify.success('Application withdrawn');
          this.load();
        });
      });
  }

  confirmInterview(interview: Interview): void {
    this.api.confirmInterview(interview.id).subscribe(() => {
      this.notify.success('Interview confirmed');
      this.load();
    });
  }
}
