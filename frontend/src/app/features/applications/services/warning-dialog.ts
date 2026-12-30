import { Injectable, inject } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { FormDialogService } from '@features/reputation/ui';
import { NotificationService } from '@shared/services/notification.service';
import { Application } from '../models/application.model';
import { ApplicationsApi } from './applications.api';

/** ADMIN: puts a warning on an application, from the list or from its page. Emits once it is done. */
@Injectable({ providedIn: 'root' })
export class WarningDialog {
  private readonly api = inject(ApplicationsApi);
  private readonly forms = inject(FormDialogService);
  private readonly notify = inject(NotificationService);

  warn(application: Application): Observable<unknown> {
    return this.forms
      .open({
        title: 'Put a warning on this application?',
        message:
          'The recruiter will no longer see it. The candidate can correct it (this lifts the warning) or delete it.',
        fields: [{ key: 'reason', label: 'Reason (the candidate will read it)', type: 'textarea', required: true, maxLength: 1000 }],
        confirmText: 'Put a warning',
        danger: true,
        submit: (value) => this.api.warn(application.id, value['reason'] as string),
      })
      .pipe(tap(() => this.notify.success('Warning sent to the candidate')));
  }
}
