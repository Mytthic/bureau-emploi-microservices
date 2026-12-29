import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { Router, RouterLink } from '@angular/router';
import { Observable, forkJoin } from 'rxjs';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatTooltipModule } from '@angular/material/tooltip';
import { AuthService } from '@core/auth/auth.service';
import { Role } from '@core/auth/roles';
import { ConfirmService } from '@shared/services/confirm.service';
import { NotificationService } from '@shared/services/notification.service';
import { EmptyState, LoadingState, PageHeader, StatusBadge } from '@shared/ui';
import {
  Application,
  ApplicationHistory,
  ApplicationStatus,
  Evaluation,
  INTERVIEW_MODE_LABELS,
  Interview,
  canDelete,
  canEdit,
  candidateLabel,
  isFinal,
  isOpenInterview,
  mapsLink,
} from '../../models/application.model';
import { jobLocation } from '../../models/job-offer.model';
import { JobOffersApi } from '../../services/job-offers.api';
import {
  ApplicationFormData,
  ApplicationFormDialog,
  ApplicationFormResult,
} from '../../components/application-form-dialog/application-form-dialog';
import {
  RescheduleRequestDialog,
  RescheduleRequestResult,
} from '../../components/reschedule-request-dialog/reschedule-request-dialog';
import { ApplicationsApi } from '../../services/applications.api';
import { OfferTitles } from '../../services/offer-titles';
import { OfferTitle } from '../../components/offer-title/offer-title';
import { CommentDialog, CommentDialogData } from '../../components/comment-dialog/comment-dialog';
import {
  InterviewDialog,
  InterviewDialogData,
  InterviewDialogResult,
} from '../../components/interview-dialog/interview-dialog';
import {
  EvaluationDialog,
  EvaluationDialogData,
  EvaluationDialogResult,
} from '../../components/evaluation-dialog/evaluation-dialog';

/** The next step a recruiter can take from a status (REJECTED is always possible before a decision). */
const NEXT_STEP: Partial<Record<ApplicationStatus, { status: ApplicationStatus; label: string; icon: string }>> = {
  SUBMITTED: { status: 'UNDER_REVIEW', label: 'Start review', icon: 'manage_search' },
  UNDER_REVIEW: { status: 'SHORTLISTED', label: 'Shortlist', icon: 'star' },
  INTERVIEWING: { status: 'ACCEPTED', label: 'Accept', icon: 'check_circle' },
};

/**
 * /applications/:id (CANDIDAT owner, RECRUTEUR of the offer, ADMIN)
 * One application: information, status history and interviews.
 * - the candidate can edit it (while SUBMITTED or warned), delete it (except once ACCEPTED),
 *   confirm a planned interview and join the online meeting;
 * - the recruiter moves it forward or rejects it, plans / reschedules / cancels / completes
 *   interviews and evaluates them;
 * - the admin supervises: puts a warning (the recruiter no longer sees it) or lifts it.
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
    MatTooltipModule,
    PageHeader,
    EmptyState,
    LoadingState,
    StatusBadge,
    OfferTitle,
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
  private readonly dialog = inject(MatDialog);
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
  /** Evaluations the recruiter opened, by interview id. */
  protected readonly evaluations = signal<Record<string, Evaluation>>({});

  protected readonly isFinal = isFinal;
  protected readonly canEdit = canEdit;
  protected readonly canDelete = canDelete;
  protected readonly isOpenInterview = isOpenInterview;
  protected readonly mapsLink = mapsLink;
  protected readonly candidateLabel = candidateLabel;
  protected readonly modeLabels = INTERVIEW_MODE_LABELS;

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
  protected readonly back = computed(() => {
    if (this.isCandidate) return { link: '/applications/mine', query: {} };
    if (this.isRecruiter) return { link: '/applications/received', query: {} };
    return { link: '/applications/all', query: {} };
  });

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

  edit(): void {
    const application = this.application();
    if (!application) return;
    this.dialog
      .open<ApplicationFormDialog, ApplicationFormData, ApplicationFormResult>(ApplicationFormDialog, {
        data: { application },
        width: '560px',
      })
      .afterClosed()
      .subscribe((result) => {
        if (!result) return;
        const message = application.warned ? 'Application corrected: the warning is lifted' : 'Application updated';
        this.run(this.api.updateWithCv(application.id, result.coverLetter, result.cv), message);
      });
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

  askAnotherDate(interview: Interview): void {
    this.dialog
      .open<RescheduleRequestDialog, unknown, RescheduleRequestResult>(RescheduleRequestDialog, { width: '480px' })
      .afterClosed()
      .subscribe((result) => {
        if (result) this.run(this.api.requestReschedule(interview.id, result), 'Request sent to the recruiter');
      });
  }

  remove(): void {
    this.confirm
      .ask({
        title: 'Delete this application?',
        message: 'It will disappear completely (also for the recruiter), with its history and interviews. This cannot be undone.',
        confirmText: 'Delete',
        danger: true,
      })
      .subscribe((yes) => {
        if (!yes) return;
        this.api.deleteMine(this.id()).subscribe(() => {
          this.notify.success('Application deleted');
          this.router.navigateByUrl('/applications/mine');
        });
      });
  }

  confirmInterview(interview: Interview): void {
    this.run(this.api.confirmInterview(interview.id), 'Interview confirmed');
  }

  // =================================================================== recruiter: status

  moveForward(): void {
    const step = this.nextStep();
    if (!step) return;
    this.askComment({
      title: step.label,
      message: `The application will move to "${step.status.replace('_', ' ').toLowerCase()}".`,
      confirmText: step.label,
    }).subscribe((comment) => {
      if (comment !== undefined) {
        this.run(this.api.changeStatus(this.id(), step.status, comment), 'Status updated');
      }
    });
  }

  reject(): void {
    this.askComment({
      title: 'Reject this application?',
      message: 'This is a final decision: the application can no longer change afterwards.',
      confirmText: 'Reject',
      danger: true,
    }).subscribe((comment) => {
      if (comment !== undefined) {
        this.run(this.api.changeStatus(this.id(), 'REJECTED', comment), 'Application rejected');
      }
    });
  }

  // =================================================================== recruiter: interviews

  planInterview(): void {
    this.withWorkplace((defaultLocation) =>
      this.openInterviewDialog({ defaultLocation }).subscribe((result) => {
        if (result) this.run(this.api.scheduleInterview(this.id(), result), 'Interview planned');
      }),
    );
  }

  reschedule(interview: Interview): void {
    this.withWorkplace((defaultLocation) =>
      this.openInterviewDialog({ interview, defaultLocation, proposedAt: interview.proposedAt }).subscribe((result) => {
        if (result) this.run(this.api.rescheduleInterview(interview.id, result), 'Interview rescheduled');
      }),
    );
  }

  /** Asks MS2 for the workplace of the job offer (empty if MS2 is not available). */
  private withWorkplace(then: (location: string) => void): void {
    const jobOfferId = this.application()?.jobOfferId;
    if (!jobOfferId) return then('');
    this.jobsApi.one(jobOfferId).subscribe((job) => then(job ? jobLocation(job) : ''));
  }

  /** Recruiter or candidate. */
  cancelInterview(interview: Interview): void {
    const message = this.isMine()
      ? 'The recruiter will see that you cancelled it.'
      : 'The candidate will see it as cancelled.';
    this.confirm
      .ask({ title: 'Cancel this interview?', message, confirmText: 'Cancel interview', cancelText: 'Keep', danger: true })
      .subscribe((yes) => {
        if (yes) this.run(this.api.cancelInterview(interview.id), 'Interview cancelled');
      });
  }

  completeInterview(interview: Interview): void {
    this.run(this.api.completeInterview(interview.id), 'Interview marked as done');
  }

  /** First evaluation of a COMPLETED interview. */
  evaluate(interview: Interview): void {
    this.openEvaluationDialog({}).subscribe((result) => {
      if (!result) return;
      this.api.evaluate(interview.id, result).subscribe((evaluation) => {
        this.notify.success('Evaluation saved');
        this.evaluations.update((all) => ({ ...all, [interview.id]: evaluation }));
      });
    });
  }

  /** Shows the evaluation of an interview (recruiter of the offer, admin). */
  showEvaluation(interview: Interview): void {
    this.api.evaluation(interview.id).subscribe((evaluation) =>
      this.evaluations.update((all) => ({ ...all, [interview.id]: evaluation })),
    );
  }

  editEvaluation(interview: Interview, evaluation: Evaluation): void {
    this.openEvaluationDialog({ evaluation }).subscribe((result) => {
      if (!result) return;
      this.api.updateEvaluation(interview.id, result).subscribe((updated) => {
        this.notify.success('Evaluation updated');
        this.evaluations.update((all) => ({ ...all, [interview.id]: updated }));
      });
    });
  }

  // =================================================================== admin: warnings

  warn(): void {
    this.askComment({
      title: 'Put a warning on this application?',
      message:
        'The recruiter will no longer see it. The candidate will see your reason and can correct it (this lifts the warning) or delete it.',
      confirmText: 'Put a warning',
      label: 'Reason (shown to the candidate)',
      required: true,
      danger: true,
    }).subscribe((reason) => {
      if (reason) this.run(this.api.warn(this.id(), reason), 'Warning sent to the candidate');
    });
  }

  liftWarning(): void {
    this.run(this.api.liftWarning(this.id()), 'Warning lifted: the recruiter sees the application again');
  }

  // =================================================================== helpers

  /** Runs an API call, shows a message and reloads the page (errors are shown by the interceptor). */
  private run(call: Observable<unknown>, successMessage: string): void {
    call.subscribe(() => {
      this.notify.success(successMessage);
      this.load();
    });
  }

  private askComment(data: CommentDialogData): Observable<string | undefined> {
    return this.dialog
      .open<CommentDialog, CommentDialogData, string>(CommentDialog, { data, width: '480px' })
      .afterClosed();
  }

  private openInterviewDialog(data: InterviewDialogData): Observable<InterviewDialogResult | undefined> {
    return this.dialog
      .open<InterviewDialog, InterviewDialogData, InterviewDialogResult>(InterviewDialog, { data, width: '520px' })
      .afterClosed();
  }

  private openEvaluationDialog(data: EvaluationDialogData): Observable<EvaluationDialogResult | undefined> {
    return this.dialog
      .open<EvaluationDialog, EvaluationDialogData, EvaluationDialogResult>(EvaluationDialog, { data, width: '520px' })
      .afterClosed();
  }
}
