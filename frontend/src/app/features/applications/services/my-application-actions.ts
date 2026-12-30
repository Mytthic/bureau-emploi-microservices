import { Injectable, inject } from '@angular/core';
import { MatDialog } from '@angular/material/dialog';
import { Observable, filter, switchMap, tap } from 'rxjs';
import { FormDialogService } from '@features/reputation/ui';
import { ConfirmService } from '@shared/services/confirm.service';
import { NotificationService } from '@shared/services/notification.service';
import {
  ApplicationFormData,
  ApplicationFormDialog,
} from '../components/application-form-dialog/application-form-dialog';
import { Application } from '../models/application.model';
import { ApplicationsApi } from './applications.api';

/**
 * What a candidate can do with an application, from the list or from its page.
 * Each method emits once it is done (nothing if the candidate cancels).
 */
@Injectable({ providedIn: 'root' })
export class MyApplicationActions {
  private readonly api = inject(ApplicationsApi);
  private readonly dialog = inject(MatDialog);
  private readonly confirm = inject(ConfirmService);
  private readonly forms = inject(FormDialogService);
  private readonly notify = inject(NotificationService);

  edit(application: Application): Observable<unknown> {
    return this.dialog
      .open<ApplicationFormDialog, ApplicationFormData, Application>(ApplicationFormDialog, {
        data: { application, submit: (cv, letter) => this.api.update(application.id, cv, letter) },
        width: '560px',
      })
      .afterClosed()
      .pipe(
        filter((saved) => !!saved),
        this.say(application.warned ? 'Application corrected: the warning is lifted' : 'Application updated'),
      );
  }

  withdraw(application: Application): Observable<unknown> {
    return this.forms
      .open({
        title: 'Withdraw this application?',
        message: 'The recruiter will see that you withdrew. You cannot apply to this offer again.',
        fields: [{ key: 'reason', label: 'Reason (optional)', type: 'textarea', maxLength: 1000 }],
        confirmText: 'Withdraw',
        danger: true,
        submit: (value) => this.api.withdraw(application.id, value['reason'] as string),
      })
      .pipe(this.say('Application withdrawn'));
  }

  remove(application: Application): Observable<unknown> {
    return this.confirm
      .ask({
        title: 'Delete this application?',
        message: 'It will disappear completely, also for the recruiter. This cannot be undone.',
        confirmText: 'Delete',
        danger: true,
      })
      .pipe(
        filter((yes) => yes),
        switchMap(() => this.api.deleteMine(application.id)),
        this.say('Application deleted'),
      );
  }

  private say(message: string) {
    return tap<unknown>(() => this.notify.success(message));
  }
}
