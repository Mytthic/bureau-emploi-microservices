import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { RouterLink } from '@angular/router';
import { ConfirmService } from '@shared/services/confirm.service';
import { NotificationService } from '@shared/services/notification.service';
import { EmptyState, LoadingState, PageHeader, StatusBadge } from '@shared/ui';
import { Enrollment, MODE_LABELS, toneOf } from '../../models/training.model';
import { TrainingsApi } from '../../services/trainings.api';

/** CANDIDAT: my enrollments, my progress and my certificates. */
@Component({
  selector: 'app-my-enrollments',
  imports: [
    DatePipe,
    RouterLink,
    MatButtonModule,
    MatCardModule,
    MatIconModule,
    MatProgressBarModule,
    PageHeader,
    EmptyState,
    LoadingState,
    StatusBadge,
  ],
  templateUrl: './my-enrollments.html',
  styleUrl: './my-enrollments.scss',
})
export class MyEnrollments implements OnInit {
  private readonly api = inject(TrainingsApi);
  private readonly notify = inject(NotificationService);
  private readonly confirm = inject(ConfirmService);

  protected readonly loading = signal(true);
  protected readonly failed = signal(false);
  protected readonly enrollments = signal<Enrollment[]>([]);
  protected readonly toneOf = toneOf;
  protected readonly modes = MODE_LABELS;

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.failed.set(false);
    this.api.myEnrollments().subscribe({
      next: (enrollments) => {
        this.enrollments.set(enrollments);
        this.loading.set(false);
      },
      error: () => {
        this.failed.set(true);
        this.loading.set(false);
      },
    });
  }

  waitsForLink(e: Enrollment): boolean {
    return (
      e.mode === 'ONLINE' && !e.meetingLink && ['REGISTERED', 'IN_PROGRESS'].includes(e.status)
    );
  }

  cancel(enrollment: Enrollment): void {
    this.confirm
      .ask({
        title: 'Cancel this enrollment?',
        message: `Your seat in "${enrollment.trainingTitle}" will be given to someone else.`,
        confirmText: 'Cancel my enrollment',
        cancelText: 'Keep it',
        danger: true,
      })
      .subscribe((yes) => {
        if (!yes) return;
        this.api.cancelEnrollment(enrollment.id).subscribe({
          next: () => {
            this.notify.success('Enrollment cancelled');
            this.load();
          },
          error: () => this.load(),
        });
      });
  }

  download(certificateId: string, trainingTitle: string): void {
    this.api.downloadCertificate(certificateId, trainingTitle).subscribe({
      next: () => this.notify.success('Certificate downloaded'),
      error: () => undefined, // the message is already shown
    });
  }
}
