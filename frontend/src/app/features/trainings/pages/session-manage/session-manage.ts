import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatSliderModule } from '@angular/material/slider';
import { RouterLink } from '@angular/router';
import { Observable, forkJoin } from 'rxjs';
import { ConfirmDialogData } from '@shared/ui/confirm-dialog/confirm-dialog';
import { ConfirmService } from '@shared/services/confirm.service';
import { NotificationService } from '@shared/services/notification.service';
import { EmptyState, LoadingState, PageHeader, StatusBadge } from '@shared/ui';
import {
  Enrollment,
  FinalResult,
  MODE_LABELS,
  TrainingSession,
  todayIso,
  toneOf,
} from '../../models/training.model';
import { SessionDialog, SessionDialogData } from '../../dialogs/session-dialog';
import { TrainingsApi } from '../../services/trainings.api';

/** FORMATEUR: run one session (start, progress, results, certificates, close). */
@Component({
  selector: 'app-session-manage',
  imports: [
    DatePipe,
    RouterLink,
    MatButtonModule,
    MatCardModule,
    MatIconModule,
    MatSliderModule,
    PageHeader,
    EmptyState,
    LoadingState,
    StatusBadge,
  ],
  templateUrl: './session-manage.html',
  styleUrl: './session-manage.scss',
})
export class SessionManage implements OnInit {
  readonly id = input.required<string>();

  private readonly api = inject(TrainingsApi);
  private readonly notify = inject(NotificationService);
  private readonly confirm = inject(ConfirmService);
  private readonly dialog = inject(MatDialog);

  protected readonly loading = signal(true);
  protected readonly session = signal<TrainingSession | null>(null);
  protected readonly enrollments = signal<Enrollment[]>([]);
  protected readonly modes = MODE_LABELS;
  protected readonly toneOf = toneOf;

  /** Same rules as the backend: not before the start date, and an online session needs its link. */
  protected readonly canStart = computed(() => {
    const session = this.session();
    return !!session && session.startDate <= todayIso() && !this.needsLink();
  });
  protected readonly needsLink = computed(() => {
    const session = this.session();
    return session?.mode === 'ONLINE' && !session.meetingLink;
  });
  /** "Passed" is possible from the last day, with a progress of 100%. */
  protected readonly lastDayReached = computed(() => (this.session()?.endDate ?? '9') <= todayIso());

  protected readonly missingResults = computed(
    () => this.enrollments().filter((e) => e.status === 'IN_PROGRESS').length,
  );

  ngOnInit(): void {
    this.load();
  }

  private load(): void {
    forkJoin({
      session: this.api.session(this.id()),
      enrollments: this.api.enrollmentsOf(this.id()),
    }).subscribe({
      next: ({ session, enrollments }) => {
        this.session.set(session);
        this.enrollments.set(enrollments);
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  edit(session: TrainingSession): void {
    this.dialog
      .open<SessionDialog, SessionDialogData, TrainingSession>(SessionDialog, {
        data: {
          title: session.trainingTitle,
          session,
          submit: (body) => this.api.updateSession(session.id, body),
        },
        width: '560px',
      })
      .afterClosed()
      .subscribe((saved) => {
        if (!saved) return;
        this.notify.success('Session saved');
        this.load();
      });
  }

  start(): void {
    this.askThen(
      {
        title: 'Start the session?',
        message: 'Enrollment closes: nobody can enroll or cancel any more.',
        confirmText: 'Start',
      },
      () => this.api.changeSession(this.id(), 'start'),
      'Session started',
    );
  }

  complete(): void {
    this.askThen(
      {
        title: 'Close the session?',
        message: 'You can still generate the certificates afterwards.',
        confirmText: 'Close the session',
      },
      () => this.api.changeSession(this.id(), 'complete'),
      'Session closed',
    );
  }

  cancel(): void {
    this.askThen(
      {
        title: 'Cancel the session?',
        message: 'All its enrollments will be cancelled too. This cannot be undone.',
        confirmText: 'Cancel the session',
        cancelText: 'Keep it',
        danger: true,
      },
      () => this.api.changeSession(this.id(), 'cancel'),
      'Session cancelled',
    );
  }

  setProgress(enrollment: Enrollment, value: number): void {
    if (value !== enrollment.progressPercentage) {
      this.run(this.api.updateProgress(enrollment.id, value), 'Progress saved');
    }
  }

  setResult(enrollment: Enrollment, result: FinalResult): void {
    const word = result === 'PASSED' ? 'passed' : 'failed';
    this.askThen(
      {
        title: `${enrollment.candidateName} ${word}?`,
        message: 'The final result cannot be changed afterwards.',
        confirmText: `Yes, ${word}`,
        danger: result === 'FAILED',
      },
      () => this.api.recordResult(enrollment.id, result),
      'Result recorded',
    );
  }

  issueCertificate(enrollment: Enrollment): void {
    this.run(this.api.issueCertificate(enrollment.id), 'Certificate generated');
  }

  download(certificateId: string, trainingTitle: string): void {
    this.api.downloadCertificate(certificateId, trainingTitle).subscribe({
      next: () => this.notify.success('Certificate downloaded'),
      error: () => undefined, // the message is already shown
    });
  }

  private askThen(
    question: ConfirmDialogData,
    call: () => Observable<unknown>,
    message: string,
  ): void {
    this.confirm.ask(question).subscribe((yes) => {
      if (yes) this.run(call(), message);
    });
  }

  private run(call: Observable<unknown>, message: string): void {
    call.subscribe({
      next: () => {
        this.notify.success(message);
        this.load();
      },
      error: () => this.load(),
    });
  }
}
