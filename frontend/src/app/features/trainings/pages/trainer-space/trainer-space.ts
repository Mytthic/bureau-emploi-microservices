import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatTableModule } from '@angular/material/table';
import { RouterLink } from '@angular/router';
import { Observable, forkJoin } from 'rxjs';
import { AuthService } from '@core/auth/auth.service';
import { ConfirmService } from '@shared/services/confirm.service';
import { NotificationService } from '@shared/services/notification.service';
import { EmptyState, LoadingState, PageHeader, StatusBadge } from '@shared/ui';
import { ProfileDialog } from '../../dialogs/profile-dialog';
import { SessionDialog } from '../../dialogs/session-dialog';
import { TrainingDialog } from '../../dialogs/training-dialog';
import {
  SessionRequest,
  Trainer,
  TrainerRequest,
  Training,
  TrainingRequest,
  TrainingSession,
  toneOf,
} from '../../models/training.model';
import { TrainingsApi } from '../../services/trainings.api';

/** FORMATEUR: my profile, my trainings and my sessions. */
@Component({
  selector: 'app-trainer-space',
  imports: [
    DatePipe,
    RouterLink,
    MatButtonModule,
    MatCardModule,
    MatIconModule,
    MatTableModule,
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
  private readonly auth = inject(AuthService);
  private readonly dialog = inject(MatDialog);
  private readonly notify = inject(NotificationService);
  private readonly confirm = inject(ConfirmService);

  protected readonly loading = signal(true);
  protected readonly failed = signal(false);
  /** null = no profile yet: it must be created first. */
  protected readonly profile = signal<Trainer | null>(null);
  protected readonly trainings = signal<Training[]>([]);
  protected readonly sessions = signal<TrainingSession[]>([]);

  protected readonly trainingColumns = ['title', 'duration', 'status', 'actions'];
  protected readonly sessionColumns = ['training', 'dates', 'seats', 'status', 'actions'];
  protected readonly toneOf = toneOf;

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

  editProfile(): void {
    const current = this.profile();
    const [firstName, ...others] = this.auth.fullName().split(' ');
    this.dialog
      .open<ProfileDialog, Partial<Trainer>, TrainerRequest>(ProfileDialog, {
        data: current ?? { firstName, lastName: others.join(' ') },
        width: '560px',
      })
      .afterClosed()
      .subscribe((body) => {
        if (!body) return;
        const call = current ? this.api.updateProfile(body) : this.api.createProfile(body);
        this.run(call, 'Profile saved');
      });
  }

  editTraining(training: Training | null): void {
    this.dialog
      .open<TrainingDialog, Training | null, TrainingRequest>(TrainingDialog, {
        data: training,
        width: '640px',
      })
      .afterClosed()
      .subscribe((body) => {
        if (!body) return;
        const call = training
          ? this.api.updateTraining(training.id, body)
          : this.api.createTraining(body);
        this.run(call, 'Training saved. The admin must approve it before you can publish it.');
      });
  }

  publish(training: Training): void {
    this.run(this.api.publish(training.id), 'Training published: everyone can see it');
  }

  planSession(training: Training): void {
    this.dialog
      .open<SessionDialog, Training, SessionRequest>(SessionDialog, {
        data: training,
        width: '560px',
      })
      .afterClosed()
      .subscribe((body) => {
        if (body) this.run(this.api.createSession(training.id, body), 'Session planned');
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
