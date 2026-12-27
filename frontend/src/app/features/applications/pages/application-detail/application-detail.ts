import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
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
  candidateLabel,
  isFinal,
} from '../../models/application.model';
import { ApplicationsApi } from '../../services/applications.api';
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
 * - the candidate can withdraw it and confirm a planned interview;
 * - the recruiter moves it forward or rejects it, plans / reschedules / cancels / completes
 *   interviews and evaluates them;
 * - the admin only looks (supervision).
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
  ],
  templateUrl: './application-detail.html',
  styleUrl: './application-detail.scss',
})
export class ApplicationDetail implements OnInit {
  /** From the URL /applications/:id */
  readonly id = input.required<string>();

  private readonly api = inject(ApplicationsApi);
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
    if (this.isRecruiter) return { link: '/applications/job', query: { jobId: this.application()?.jobOfferId } };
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

  withdraw(): void {
    this.confirm
      .ask({
        title: 'Withdraw this application?',
        message: 'The recruiter will no longer process it and planned interviews will be cancelled.',
        confirmText: 'Withdraw',
        danger: true,
      })
      .subscribe((yes) => {
        if (yes) this.run(this.api.withdraw(this.id()), 'Application withdrawn');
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
    this.openInterviewDialog({}).subscribe((result) => {
      if (result) this.run(this.api.scheduleInterview(this.id(), result), 'Interview planned');
    });
  }

  reschedule(interview: Interview): void {
    this.openInterviewDialog({ interview }).subscribe((result) => {
      if (result) this.run(this.api.rescheduleInterview(interview.id, result), 'Interview rescheduled');
    });
  }

  cancelInterview(interview: Interview): void {
    this.confirm
      .ask({ title: 'Cancel this interview?', message: 'The candidate will see it as cancelled.', confirmText: 'Cancel interview', cancelText: 'Keep', danger: true })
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
