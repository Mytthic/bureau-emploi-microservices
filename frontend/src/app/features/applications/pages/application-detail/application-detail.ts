import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { Router, RouterLink } from '@angular/router';
import { filter, forkJoin, switchMap } from 'rxjs';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { AuthService } from '@core/auth/auth.service';
import { Role } from '@core/auth/roles';
import { JobsApi } from '@features/jobs/services/jobs.api';
import { FormDialogService } from '@features/reputation/ui';
import { ConfirmService } from '@shared/services/confirm.service';
import { NotificationService } from '@shared/services/notification.service';
import { EmptyState, LoadingState, PageHeader, StatusBadge } from '@shared/ui';
import {
  Application,
  ApplicationHistory,
  ApplicationStatus,
  Interview,
  canDelete,
  canEdit,
  canWithdraw,
  candidateLabel,
  isFinal,
} from '../../models/application.model';
import { InterviewCard } from '../../components/interview-card/interview-card';
import { ApplicationsApi } from '../../services/applications.api';
import { InterviewPlanner } from '../../services/interview-planner';
import { JobOffersApi } from '../../services/job-offers.api';
import { MyApplicationActions } from '../../services/my-application-actions';
import { OfferTitles } from '../../services/offer-titles';
import { WarningDialog } from '../../services/warning-dialog';

/** The next step a recruiter can take from a status (REJECTED is always possible before a decision). */
interface NextStep {
  status: ApplicationStatus;
  label: string;
  icon: string;
  message: string;
}

const NEXT_STEP: Partial<Record<ApplicationStatus, NextStep>> = {
  SUBMITTED: {
    status: 'UNDER_REVIEW',
    label: 'Start review',
    icon: 'manage_search',
    message: 'The candidate will see that you are reading the application.',
  },
  UNDER_REVIEW: {
    status: 'SHORTLISTED',
    label: 'Shortlist',
    icon: 'star',
    message: 'You keep this candidate. You can then plan an interview.',
  },
  INTERVIEWING: {
    status: 'ACCEPTED',
    label: 'Accept',
    icon: 'check_circle',
    message: 'You hire this candidate. This is a final decision.',
  },
};

/**
 * /applications/:id (CANDIDAT owner, RECRUTEUR of the offer, ADMIN)
 * One application: information, status history and interviews.
 * - the candidate can edit or delete it (while SUBMITTED or warned), then only withdraw it;
 * - the recruiter moves it forward or rejects it, and plans interviews;
 * - the admin supervises: puts a warning (the recruiter no longer sees it) or lifts it.
 * The buttons of an interview are in <app-interview-card>.
 * The backend checks every rule again: these buttons are only shown when the action makes sense.
 */
@Component({
  selector: 'app-application-detail',
  imports: [
    DatePipe,
    RouterLink,
    MatButtonModule,
    MatCardModule,
    MatIconModule,
    PageHeader,
    EmptyState,
    LoadingState,
    StatusBadge,
    InterviewCard,
  ],
  templateUrl: './application-detail.html',
  styleUrls: ['./application-detail.scss', '../../applications.shared.scss'],
})
export class ApplicationDetail implements OnInit {
  /** From the URL /applications/:id */
  readonly id = input.required<string>();

  private readonly api = inject(ApplicationsApi);
  private readonly router = inject(Router);
  private readonly jobsApi = inject(JobOffersApi);
  private readonly titles = inject(OfferTitles);
  private readonly jobs = inject(JobsApi);
  private readonly actions = inject(MyApplicationActions);
  private readonly warnings = inject(WarningDialog);
  private readonly planner = inject(InterviewPlanner);
  private readonly forms = inject(FormDialogService);
  private readonly confirm = inject(ConfirmService);
  private readonly notify = inject(NotificationService);
  protected readonly auth = inject(AuthService);

  protected readonly isCandidate = this.auth.hasRole(Role.CANDIDAT);
  protected readonly isRecruiter = this.auth.hasRole(Role.RECRUTEUR);
  protected readonly isAdmin = this.auth.hasRole(Role.ADMIN);

  protected readonly loading = signal(true);
  protected readonly failed = signal(false);
  protected readonly application = signal<Application | null>(null);
  protected readonly history = signal<ApplicationHistory[]>([]);
  protected readonly interviews = signal<Interview[]>([]);
  protected readonly isFinal = isFinal;
  protected readonly canEdit = canEdit;
  protected readonly canDelete = canDelete;
  protected readonly canWithdraw = canWithdraw;
  protected readonly candidateLabel = candidateLabel;

  protected readonly offer = computed(() => this.titles.of(this.application()?.jobOfferId ?? ''));

  /** The next step button for the recruiter (Start review, Shortlist, Accept). */
  protected readonly nextStep = computed(() => {
    const a = this.application();
    return a ? NEXT_STEP[a.status] : undefined;
  });

  /** An interview can be planned for a SHORTLISTED or INTERVIEWING application. */
  protected readonly canPlanInterview = computed(() => {
    const status = this.application()?.status;
    return this.isRecruiter && (status === 'SHORTLISTED' || status === 'INTERVIEWING');
  });

  /** Where "Back" goes, depending on the role. */
  protected readonly back =
    '/applications/' + (this.isCandidate ? 'mine' : this.isRecruiter ? 'received' : 'all');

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
        this.titles.load([application.jobOfferId]);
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

  // =================================================================== candidate

  edit(application: Application): void {
    this.actions.edit(application).subscribe(() => this.load());
  }

  withdraw(application: Application): void {
    this.actions.withdraw(application).subscribe(() => this.load());
  }

  remove(application: Application): void {
    this.actions.remove(application).subscribe(() => this.router.navigateByUrl(this.back));
  }

  /** Opens the CV (PDF) in a new tab. The tab is opened first, so the browser does not block it. */
  viewCv(): void {
    const tab = window.open('', '_blank');
    this.api.cv(this.id()).subscribe({
      next: (blob) => {
        const url = URL.createObjectURL(blob);
        if (tab) {
          tab.location.href = url;
        } else {
          window.location.href = url;
        }
        setTimeout(() => URL.revokeObjectURL(url), 60_000);
      },
      error: () => tab?.close(),
    });
  }

  // =================================================================== recruiter: status

  moveForward(application: Application): void {
    const step = this.nextStep();
    if (!step) return;
    this.forms
      .open({
        title: step.label,
        message: step.message,
        fields: [{ key: 'comment', label: 'Comment (optional, the candidate can read it)', type: 'textarea', maxLength: 1000 }],
        confirmText: step.label,
        submit: (value) => this.api.changeStatus(this.id(), step.status, value['comment'] as string),
      })
      .subscribe(() => {
        this.done('Status updated');
        if (step.status === 'ACCEPTED') this.proposeToClose(application.jobOfferId);
      });
  }

  /** Someone was hired: is the offer finished? (Only asked while the offer is still open.) */
  private proposeToClose(jobOfferId: string): void {
    this.jobsApi
      .one(jobOfferId)
      .pipe(
        filter((job) => job?.status === 'PUBLISHED'),
        switchMap((job) =>
          this.confirm.ask({
            title: 'Close this offer?',
            message: `If you are no longer looking for someone, close "${job!.title}": nobody can apply any more. The other applications stay in your list.`,
            confirmText: 'Close the offer',
            cancelText: 'Keep it open',
          }),
        ),
        filter((yes) => yes),
        switchMap(() => this.jobs.closeOffer(jobOfferId)),
      )
      .subscribe(() => this.notify.success('Offer closed'));
  }

  reject(): void {
    this.forms
      .open({
        title: 'Reject this application?',
        message: 'This is a final decision.',
        fields: [{ key: 'comment', label: 'Reason (the candidate will read it)', type: 'textarea', required: true, maxLength: 1000 }],
        confirmText: 'Reject',
        danger: true,
        submit: (value) => this.api.changeStatus(this.id(), 'REJECTED', value['comment'] as string),
      })
      .subscribe(() => this.done('Application rejected'));
  }

  planInterview(application: Application): void {
    this.planner.plan(application.id, application.jobOfferId).subscribe(() => this.done('Interview planned'));
  }

  // =================================================================== admin: warnings

  warn(application: Application): void {
    this.warnings.warn(application).subscribe(() => this.load());
  }

  liftWarning(): void {
    this.api.liftWarning(this.id()).subscribe(() => this.done('Warning lifted: the recruiter sees the application again'));
  }

  // =================================================================== helpers

  private done(message: string): void {
    this.notify.success(message);
    this.load();
  }
}
