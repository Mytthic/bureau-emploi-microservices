import { Component, OnInit, computed, inject, signal } from '@angular/core';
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
import { Application, canDelete, canEdit } from '../../models/application.model';
import { ApplicationsApi } from '../../services/applications.api';
import { OfferTitles } from '../../services/offer-titles';
import { OfferTitle } from '../../components/offer-title/offer-title';
import {
  ApplicationFormData,
  ApplicationFormDialog,
  ApplicationFormResult,
} from '../../components/application-form-dialog/application-form-dialog';

/**
 * CANDIDAT: /applications/mine
 * My applications: apply, edit (while SUBMITTED or warned), delete (except once ACCEPTED), open the details.
 * A warned application shows the reason given by the administrator.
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
    OfferTitle,
  ],
  templateUrl: './my-applications.html',
  styleUrl: '../../applications.shared.scss',
})
export class MyApplications implements OnInit {
  private readonly api = inject(ApplicationsApi);
  private readonly titles = inject(OfferTitles);
  private readonly dialog = inject(MatDialog);
  private readonly confirm = inject(ConfirmService);
  private readonly notify = inject(NotificationService);

  protected readonly loading = signal(false);
  protected readonly failed = signal(false);
  protected readonly applications = signal<Application[]>([]);
  protected readonly hasWarning = computed(() => this.applications().some((a) => a.warned));

  protected readonly columns = ['jobOffer', 'status', 'appliedAt', 'actions'];
  protected readonly canEdit = canEdit;
  protected readonly canDelete = canDelete;

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.failed.set(false);
    this.api.mine().subscribe({
      next: (list) => {
        this.titles.load(list.map((a) => a.jobOfferId));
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

  edit(application: Application): void {
    this.openForm({ application }).subscribe((result) => {
      if (!result) return;
      this.api.updateWithCv(application.id, result.coverLetter, result.cv).subscribe(() => {
        this.notify.success(application.warned ? 'Application corrected: the warning is lifted' : 'Application updated');
        this.load();
      });
    });
  }

  remove(application: Application): void {
    this.confirm
      .ask({
        title: 'Delete this application?',
        message: 'It will disappear completely (also for the recruiter), with its history and interviews. This cannot be undone.',
        confirmText: 'Delete',
        danger: true,
      })
      .subscribe((yes) => {
        if (!yes) return;
        this.api.deleteMine(application.id).subscribe(() => {
          this.notify.success('Application deleted');
          this.load();
        });
      });
  }

  private openForm(data: ApplicationFormData) {
    return this.dialog
      .open<ApplicationFormDialog, ApplicationFormData, ApplicationFormResult>(ApplicationFormDialog, {
        data,
        width: '560px',
      })
      .afterClosed();
  }
}
