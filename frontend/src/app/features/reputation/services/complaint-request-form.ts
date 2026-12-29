import { Injectable, inject } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { NotificationService } from '@shared/services/notification.service';
import { ComplaintRequest, ComplaintRequestCreate } from '../models/complaint.model';
import { FollowUp } from '../models/follow-up.model';
import { FormDialogService, FormField } from '../ui';
import { ReputationApi } from './reputation.api';

/**
 * CANDIDAT: the form "ask for help", used by two pages.
 * With a follow-up, the company is already known, so we do not ask for it.
 */
@Injectable({ providedIn: 'root' })
export class ComplaintRequestForm {
  private readonly api = inject(ReputationApi);
  private readonly forms = inject(FormDialogService);
  private readonly notify = inject(NotificationService);

  open(followUp?: FollowUp): Observable<ComplaintRequest> {
    const company: FormField[] = followUp
      ? []
      : [
          {
            key: 'targetRecruiterId',
            label: 'Company reference',
            type: 'reference',
            required: true,
            hint: 'The company gives you this reference',
          },
        ];
    const known = followUp
      ? { targetRecruiterId: followUp.recruiterId, followUpId: followUp.id }
      : {};

    return this.forms
      .open<ComplaintRequest>({
        title: 'Ask a mediation agent for help',
        message: 'Your request is confidential. An agent reads it and answers you here.',
        fields: [
          ...company,
          { key: 'subject', label: 'Subject', type: 'text', required: true, maxLength: 255 },
          {
            key: 'description',
            label: 'What happened?',
            type: 'textarea',
            required: true,
            maxLength: 4000,
          },
        ],
        confirmText: 'Send the request',
        submit: (v) =>
          this.api.createComplaintRequest({ ...v, ...known } as unknown as ComplaintRequestCreate),
      })
      .pipe(tap(() => this.notify.success('Request sent to the mediation agents')));
  }
}
