import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe, NgTemplateOutlet } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatTableModule } from '@angular/material/table';
import { MatTabsModule } from '@angular/material/tabs';
import { RouterLink } from '@angular/router';
import { Observable, forkJoin } from 'rxjs';
import { ConfirmService } from '@shared/services/confirm.service';
import { NotificationService } from '@shared/services/notification.service';
import { EmptyState, LoadingState, PageHeader, StatusBadge } from '@shared/ui';
import { SessionDialog, SessionDialogData } from '../../dialogs/session-dialog';
import { TrainingDialog } from '../../dialogs/training-dialog';
import {
  Trainer,
  Training,
  TrainingSession,
  isOpenSession,
  shownStatus,
  toneOf,
} from '../../models/training.model';
import { TrainingsApi } from '../../services/trainings.api';

/** FORMATEUR: my profile, my trainings and my sessions. */
@Component({
  selector: 'app-trainer-space',
  imports: [
    DatePipe,
    NgTemplateOutlet,
    RouterLink,
    MatButtonModule,
    MatCardModule,
    MatIconModule,
    MatTableModule,
    MatTabsModule,
    PageHeader,
    EmptyState,
    LoadingState,
    StatusBadge,
  ],
  templateUrl: './trainer-space.html',
  styleUrl: './trainer-space.scss',
})
export class TrainerSpace implements OnInit {
  private readonly api = inject(TrainingsApi);
  private readonly dialog = inject(MatDialog);
  private readonly notify = inject(NotificationService);
  private readonly confirm = inject(ConfirmService);

  protected readonly loading = signal(true);
  protected readonly failed = signal(false);
  /** null = no profile yet: it must be created first. */
  protected readonly profile = signal<Trainer | null>(null);
  protected readonly trainings = signal<Training[]>([]);
  protected readonly sessions = signal<TrainingSession[]>([]);

  /** The tabs: what the trainer still works on, and the rest. */
  protected readonly activeTrainings = computed(() => this.trainings().filter((t) => t.status !== 'ARCHIVED'));
  protected readonly closedTrainings = computed(() => this.trainings().filter((t) => t.status === 'ARCHIVED'));
  protected readonly activeSessions = computed(() => this.sessions().filter(isOpenSession));
  protected readonly closedSessions = computed(() => this.sessions().filter((s) => !isOpenSession(s)));

  protected readonly trainingColumns = ['title', 'duration', 'status', 'actions'];
  protected readonly sessionColumns = ['training', 'dates', 'seats', 'status', 'actions'];
  protected readonly toneOf = toneOf;
  protected readonly shownStatus = shownStatus;

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.failed.set(false);
    this.api.myProfile().subscribe({
      next: (profile) => {
        this.profile.set(profile);
        this.loadWork();
      },
      error: (error: HttpErrorResponse) => {
        this.failed.set(error.status !== 404);
        this.loading.set(false);
      },
    });
  }

  private loadWork(): void {
    forkJoin({ trainings: this.api.myTrainings(), sessions: this.api.mySessions() }).subscribe({
      next: ({ trainings, sessions }) => {
        this.trainings.set(trainings);
        this.sessions.set(sessions);
        this.loading.set(false);
      },
      error: () => {
        this.failed.set(true);
        this.loading.set(false);
      },
    });
  }

  editTraining(training: Training | null): void {
    this.dialog
      .open<TrainingDialog, Training | null, Training>(TrainingDialog, {
        data: training,
        width: '640px',
      })
      .afterClosed()
      .subscribe((saved) => {
        if (saved) {
          this.notify.success(
            saved.status === 'DRAFT'
              ? 'Draft saved. Submit it to the admin when it is ready.'
              : 'Training sent to the admin for approval',
          );
        }
        this.load(); // also after "Cancel": a draft can be saved even if its submission failed
      });
  }

  submit(training: Training): void {
    this.run(this.api.submit(training.id), 'Training sent to the admin for approval');
  }

  publish(training: Training): void {
    this.run(this.api.publish(training.id), 'Training published: everyone can see it');
  }

  planSession(training: Training): void {
    this.dialog
      .open<SessionDialog, SessionDialogData, TrainingSession>(SessionDialog, {
        data: {
          title: training.title,
          session: null,
          submit: (body) => this.api.createSession(training.id, body),
        },
        width: '560px',
      })
      .afterClosed()
      .subscribe((session) => {
        if (!session) return;
        this.notify.success('Session planned');
        this.load();
      });
  }

  archive(training: Training): void {
    this.confirm
      .ask({
        title: 'Archive this training?',
        message: `"${training.title}" will leave the catalogue. This cannot be undone.`,
        confirmText: 'Archive',
        danger: true,
      })
      .subscribe((yes) => {
        if (yes) this.run(this.api.archive(training.id), 'Training archived');
      });
  }

  /** Sends the request, shows the message and reloads. Errors are shown by the interceptor. */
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
