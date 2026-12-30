import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { DatePipe, formatDate } from '@angular/common';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatChipsModule } from '@angular/material/chips';
import { MatIconModule } from '@angular/material/icon';
import { RouterLink } from '@angular/router';
import { forkJoin, of } from 'rxjs';
import { AuthService } from '@core/auth/auth.service';
import { Role } from '@core/auth/roles';
import { ConfirmService } from '@shared/services/confirm.service';
import { NotificationService } from '@shared/services/notification.service';
import { EmptyState, LoadingState, PageHeader, StatusBadge } from '@shared/ui';
import {
  Enrollment,
  MODE_LABELS,
  Training,
  TrainingSession,
  todayIso,
  toneOf,
} from '../../models/training.model';
import { TrainingsApi } from '../../services/trainings.api';

/** One training and its sessions. A candidate enrolls here, a visitor is asked to log in. */
@Component({
  selector: 'app-training-detail',
  imports: [
    DatePipe,
    RouterLink,
    MatButtonModule,
    MatCardModule,
    MatChipsModule,
    MatIconModule,
    PageHeader,
    EmptyState,
    LoadingState,
    StatusBadge,
  ],
  templateUrl: './training-detail.html',
  styleUrl: './training-detail.scss',
})
export class TrainingDetail implements OnInit {
  /** From the URL /trainings/:id (withComponentInputBinding in app.config.ts). */
  readonly id = input.required<string>();

  private readonly api = inject(TrainingsApi);
  private readonly notify = inject(NotificationService);
  private readonly confirm = inject(ConfirmService);
  protected readonly auth = inject(AuthService);

  protected readonly isCandidate = this.auth.hasRole(Role.CANDIDAT);
  protected readonly loading = signal(true);
  protected readonly busy = signal(false);
  protected readonly training = signal<Training | null>(null);
  protected readonly sessions = signal<TrainingSession[]>([]);
  private readonly enrolledIn = signal<Set<string>>(new Set());

  /** Cancelled sessions are not interesting for the public. */
  protected readonly shown = computed(() =>
    this.sessions().filter((s) => s.status !== 'CANCELLED'),
  );

  protected readonly modes = MODE_LABELS;
  protected readonly toneOf = toneOf;

  ngOnInit(): void {
    this.load();
  }

  private load(): void {
    forkJoin({
      training: this.api.training(this.id()),
      sessions: this.api.sessionsOf(this.id()),
      mine: this.isCandidate ? this.api.myEnrollments() : of<Enrollment[]>([]),
    }).subscribe({
      next: ({ training, sessions, mine }) => {
        this.training.set(training);
        this.sessions.set(sessions);
        this.enrolledIn.set(
          new Set(mine.filter((e) => e.status !== 'CANCELLED').map((e) => e.sessionId)),
        );
        this.loading.set(false);
      },
      error: () => this.loading.set(false),
    });
  }

  isEnrolled(session: TrainingSession): boolean {
    return this.enrolledIn().has(session.id);
  }

  isOpen(session: TrainingSession): boolean {
    return session.status === 'SCHEDULED' && session.startDate >= todayIso();
  }

  enroll(session: TrainingSession): void {
    this.confirm
      .ask({
        title: 'Enroll in this session?',
        message: `${session.trainingTitle}, starting on ${formatDate(session.startDate, 'mediumDate', 'en-US')}. You can cancel until the session starts.`,
        confirmText: 'Enroll',
      })
      .subscribe((yes) => {
        if (!yes) return;
        this.busy.set(true);
        this.api.enroll(session.id).subscribe({
          next: () => {
            this.notify.success('You are enrolled');
            this.busy.set(false);
            this.load();
          },
          // e.g. someone took the last seat: reload to show the real number of seats
          error: () => {
            this.busy.set(false);
            this.load();
          },
        });
      });
  }
}
