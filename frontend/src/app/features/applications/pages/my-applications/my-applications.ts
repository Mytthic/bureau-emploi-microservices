import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatDialog } from '@angular/material/dialog';
import { MatIconModule } from '@angular/material/icon';
import { MatTableModule } from '@angular/material/table';
import { MatTooltipModule } from '@angular/material/tooltip';
import { ConfirmService } from '@shared/services/confirm.service';
import { NotificationService } from '@shared/services/notification.service';
import { EmptyState, LoadingState, PageHeader, StatusBadge } from '@shared/ui';
import { Application, ApplicationRequest, isFinal } from '../../models/application.model';
import { ApplicationsApi } from '../../services/applications.api';
import {
  ApplicationFormData,
  ApplicationFormDialog,
} from '../../components/application-form-dialog/application-form-dialog';

/**
 * CANDIDAT: /applications/mine
 * My applications: apply, edit (while SUBMITTED), withdraw (before a final decision), open the details.
 */
@Component({
  selector: 'app-my-applications',
  imports: [
    DatePipe,
    RouterLink,
    MatButtonModule,
    MatCardModule,
    MatIconModule,
    MatTableModule,
    MatTooltipModule,
    PageHeader,
    EmptyState,
    LoadingState,
    StatusBadge,
  ],
  templateUrl: './my-applications.html',
})
export class MyApplications implements OnInit {
  private readonly api = inject(ApplicationsApi);
  private readonly dialog = inject(MatDialog);
  private readonly confirm = inject(ConfirmService);
  private readonly notify = inject(NotificationService);

  protected readonly loading = signal(false);
  protected readonly failed = signal(false);
  protected readonly applications = signal<Application[]>([]);

  protected readonly columns = ['jobOffer', 'status', 'appliedAt', 'actions'];
  protected readonly isFinal = isFinal;

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.failed.set(false);
    this.api.mine().subscribe({
      next: (list) => {
        this.applications.set(list);
        this.loading.set(false);
      },
      // the error message is already shown by the HTTP error interceptor
      error: () => {
        this.failed.set(true);
        this.loading.set(false);
      },
    });
  }

  apply(): void {
    this.openForm({}).subscribe((body) => {
      if (!body) return;
      this.api.apply(body).subscribe(() => {
        this.notify.success('Application sent');
        this.load();
      });
    });
  }

  edit(application: Application): void {
    this.openForm({ application }).subscribe((body) => {
      if (!body) return;
      this.api.update(application.id, body).subscribe(() => {
        this.notify.success('Application updated');
        this.load();
      });
    });
  }

  withdraw(application: Application): void {
    this.confirm
      .ask({
        title: 'Withdraw this application?',
        message: 'The recruiter will no longer process it. This cannot be undone.',
        confirmText: 'Withdraw',
        danger: true,
      })
      .subscribe((yes) => {
        if (!yes) return;
        this.api.withdraw(application.id).subscribe(() => {
          this.notify.success('Application withdrawn');
          this.load();
        });
      });
  }

  private openForm(data: ApplicationFormData) {
    return this.dialog
      .open<ApplicationFormDialog, ApplicationFormData, ApplicationRequest>(ApplicationFormDialog, {
        data,
        width: '560px',
      })
      .afterClosed();
  }
}
