import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { MatSlideToggleModule } from '@angular/material/slide-toggle';
import { MatTableModule } from '@angular/material/table';
import { RouterLink } from '@angular/router';
import { Observable, forkJoin } from 'rxjs';
import { ConfirmService } from '@shared/services/confirm.service';
import { NotificationService } from '@shared/services/notification.service';
import { EmptyState, LoadingState, PageHeader, StatusBadge } from '@shared/ui';
import { FormDialogService } from '@features/reputation/ui';
import { Trainer, Training, toneOf } from '../../models/training.model';
import { TrainingsApi } from '../../services/trainings.api';

/** ADMIN: approve the trainings, see the whole catalogue, activate the trainers. */
@Component({
  selector: 'app-training-admin',
  imports: [
    DatePipe,
    RouterLink,
    MatButtonModule,
    MatCardModule,
    MatIconModule,
    MatSlideToggleModule,
    MatTableModule,
    PageHeader,
    EmptyState,
    LoadingState,
    StatusBadge,
  ],
  templateUrl: './training-admin.html',
  styleUrl: './training-admin.scss',
})
export class TrainingAdmin implements OnInit {
  private readonly api = inject(TrainingsApi);
  private readonly notify = inject(NotificationService);
  private readonly confirm = inject(ConfirmService);
  private readonly forms = inject(FormDialogService);

  protected readonly loading = signal(true);
  protected readonly failed = signal(false);
  private readonly trainings = signal<Training[]>([]);
  protected readonly trainers = signal<Trainer[]>([]);

  protected readonly toApprove = computed(() =>
    this.trainings().filter((t) => t.status === 'SUBMITTED'),
  );
  protected readonly others = computed(() => this.trainings().filter((t) => t.status !== 'SUBMITTED'));

  protected readonly trainingColumns = ['title', 'trainer', 'status', 'actions'];
  protected readonly trainerColumns = ['name', 'specialty', 'active'];
  protected readonly toneOf = toneOf;

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.failed.set(false);
    forkJoin({ trainings: this.api.allTrainings(), trainers: this.api.trainers() }).subscribe({
      next: ({ trainings, trainers }) => {
        this.trainings.set(trainings);
        this.trainers.set(trainers);
        this.loading.set(false);
      },
      error: () => {
        this.failed.set(true);
        this.loading.set(false);
      },
    });
  }

  approve(training: Training): void {
    this.run(this.api.approve(training.id), 'Training approved: its trainer can publish it');
  }

  reject(training: Training): void {
    this.forms
      .open<Training>({
        title: `Refuse "${training.title}"?`,
        fields: [
          {
            key: 'reason',
            label: 'Reason',
            type: 'textarea',
            required: true,
            maxLength: 500,
            hint: 'The trainer reads it, corrects the training and submits it again',
          },
        ],
        confirmText: 'Refuse',
        danger: true,
        submit: (value) => this.api.reject(training.id, value['reason'] as string),
      })
      .subscribe(() => {
        this.notify.success('Training refused: its trainer sees the reason');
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

  setActive(trainer: Trainer, active: boolean): void {
    this.run(
      this.api.setTrainerActive(trainer.id, active),
      active ? 'Trainer activated' : 'Trainer deactivated',
    );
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
