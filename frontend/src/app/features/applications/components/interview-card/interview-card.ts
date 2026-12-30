import { Component, computed, inject, input, output, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { Observable, filter, switchMap } from 'rxjs';
import { MatButtonModule } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { AuthService } from '@core/auth/auth.service';
import { Role } from '@core/auth/roles';
import { ConfirmService } from '@shared/services/confirm.service';
import { NotificationService } from '@shared/services/notification.service';
import { StatusBadge } from '@shared/ui';
import {
  Evaluation,
  INTERVIEW_MODE_LABELS,
  Interview,
  candidateLabel,
  isFinal,
  isOpenInterview,
  mapsLink,
} from '../../models/application.model';
import { ApplicationsApi } from '../../services/applications.api';
import { OfferTitles } from '../../services/offer-titles';
import { EvaluationDialog, EvaluationDialogData } from '../evaluation-dialog/evaluation-dialog';
import { InterviewPlanner } from '../../services/interview-planner';
import {
  RescheduleRequestData,
  RescheduleRequestDialog,
} from '../reschedule-request-dialog/reschedule-request-dialog';

/**
 * One interview, with the buttons of the person who reads it:
 *   - candidate: confirm, ask for another date, cancel, join the meeting;
 *   - recruiter: reschedule, cancel, mark as done (once it has started), evaluate, join the meeting;
 *   - admin: read the evaluation.
 * Used in the page of an application, and in "My interviews" ([showApplication]="true").
 */
@Component({
  selector: 'app-interview-card',
  imports: [DatePipe, RouterLink, MatButtonModule, MatIconModule, StatusBadge],
  templateUrl: './interview-card.html',
  styleUrl: './interview-card.scss',
})
export class InterviewCard {
  readonly interview = input.required<Interview>();
  /** Also shows the job offer and the candidate, with a link to the application. */
  readonly showApplication = input(false);
  /** The interview has changed: the page loads its data again. */
  readonly changed = output<void>();

  private readonly api = inject(ApplicationsApi);
  private readonly auth = inject(AuthService);
  private readonly dialog = inject(MatDialog);
  private readonly confirm = inject(ConfirmService);
  private readonly notify = inject(NotificationService);
  private readonly planner = inject(InterviewPlanner);
  private readonly titles = inject(OfferTitles);

  protected readonly isCandidate = this.auth.hasRole(Role.CANDIDAT);
  protected readonly isRecruiter = this.auth.hasRole(Role.RECRUTEUR);

  protected readonly offer = computed(() => this.titles.of(this.interview().jobOfferId));
  protected readonly isOpen = computed(() => isOpenInterview(this.interview().status));
  protected readonly started = computed(() => new Date(this.interview().scheduledAt) <= new Date());
  /** No more evaluation once the recruiter has decided. */
  protected readonly decided = computed(() => isFinal(this.interview().applicationStatus));
  protected readonly evaluation = signal<Evaluation | null>(null);

  protected readonly candidateLabel = candidateLabel;
  protected readonly mapsLink = mapsLink;
  protected readonly modeLabels = INTERVIEW_MODE_LABELS;

  // ---------------------------------------------------------------- candidate

  confirmDate(): void {
    this.run(this.api.confirmInterview(this.interview().id), 'Interview confirmed');
  }

  askAnotherDate(): void {
    this.run(
      this.dialog
        .open<RescheduleRequestDialog, RescheduleRequestData, Interview>(RescheduleRequestDialog, {
          data: { submit: (value) => this.api.requestReschedule(this.interview().id, value) },
          width: '480px',
        })
        .afterClosed()
        .pipe(filter((saved) => !!saved)),
      'Request sent to the recruiter',
    );
  }

  // ---------------------------------------------------------------- candidate and recruiter

  cancel(): void {
    this.run(
      this.confirm
        .ask({
          title: 'Cancel this interview?',
          message: `The ${this.isCandidate ? 'recruiter' : 'candidate'} will see that you cancelled it.`,
          confirmText: 'Cancel interview',
          cancelText: 'Keep',
          danger: true,
        })
        .pipe(
          filter((yes) => yes),
          switchMap(() => this.api.cancelInterview(this.interview().id)),
        ),
      'Interview cancelled',
    );
  }

  // ---------------------------------------------------------------- recruiter

  reschedule(): void {
    this.run(this.planner.reschedule(this.interview()), 'Interview rescheduled');
  }

  complete(): void {
    this.run(this.api.completeInterview(this.interview().id), 'Interview marked as done');
  }

  /** First evaluation, or correction of the one that is shown. */
  evaluate(evaluation?: Evaluation): void {
    const id = this.interview().id;
    this.dialog
      .open<EvaluationDialog, EvaluationDialogData, Evaluation>(EvaluationDialog, {
        data: {
          evaluation,
          submit: (value) => (evaluation ? this.api.updateEvaluation(id, value) : this.api.evaluate(id, value)),
        },
        width: '520px',
      })
      .afterClosed()
      .subscribe((saved) => {
        if (!saved) return;
        this.evaluation.set(saved);
        this.notify.success('Evaluation saved');
      });
  }

  /** Recruiter and admin. */
  showEvaluation(): void {
    this.api.evaluation(this.interview().id).subscribe((evaluation) => this.evaluation.set(evaluation));
  }

  /** Runs a call, shows a message and tells the page (errors are shown by the interceptor). */
  private run(call: Observable<unknown>, successMessage: string): void {
    call.subscribe(() => {
      this.notify.success(successMessage);
      this.changed.emit();
    });
  }
}
