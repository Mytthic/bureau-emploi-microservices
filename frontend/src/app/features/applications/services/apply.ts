import { Injectable, inject, signal } from '@angular/core';
import { MatDialog } from '@angular/material/dialog';
import { Router } from '@angular/router';
import { NotificationService } from '@shared/services/notification.service';
import {
  ApplicationFormData,
  ApplicationFormDialog,
} from '../components/application-form-dialog/application-form-dialog';
import { Application } from '../models/application.model';
import { JobOffer } from '../models/job-offer.model';
import { ApplicationsApi } from './applications.api';

/** Apply to an offer from any page. Used by <app-apply-button>. */
@Injectable({ providedIn: 'root' })
export class Apply {
  private readonly api = inject(ApplicationsApi);
  private readonly dialog = inject(MatDialog);
  private readonly notify = inject(NotificationService);
  private readonly router = inject(Router);

  /** The offers where the candidate already applied. */
  readonly applied = signal<ReadonlySet<string>>(new Set());

  /** Called by the pages that show the button to a candidate. */
  load(): void {
    this.api.mine().subscribe({
      next: (mine) => this.applied.set(new Set(mine.map((a) => a.jobOfferId))),
      error: () => {}, // the message is shown by the HTTP error interceptor
    });
  }

  open(job: JobOffer): void {
    this.dialog
      .open<ApplicationFormDialog, ApplicationFormData, Application>(ApplicationFormDialog, {
        data: { job, submit: (cv, letter) => this.api.apply(job.id, cv!, letter) },
        width: '560px',
      })
      .afterClosed()
      .subscribe((sent) => {
        if (!sent) return;
        this.notify.success('Application sent');
        this.router.navigateByUrl('/applications/mine');
      });
  }
}
