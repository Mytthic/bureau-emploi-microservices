import { Injectable, inject } from '@angular/core';
import { MatDialog } from '@angular/material/dialog';
import { Observable, filter, map, switchMap } from 'rxjs';
import {
  InterviewDialog,
  InterviewDialogData,
} from '../components/interview-dialog/interview-dialog';
import { Interview } from '../models/application.model';
import { jobLocation } from '../models/job-offer.model';
import { ApplicationsApi } from './applications.api';
import { JobOffersApi } from './job-offers.api';

/** RECRUTEUR: plans an interview or moves it. The workplace of the offer (MS2) is proposed as the place. */
@Injectable({ providedIn: 'root' })
export class InterviewPlanner {
  private readonly api = inject(ApplicationsApi);
  private readonly jobs = inject(JobOffersApi);
  private readonly dialog = inject(MatDialog);

  plan(applicationId: string, jobOfferId: string): Observable<Interview> {
    return this.open(jobOfferId, {
      submit: (value) => this.api.scheduleInterview(applicationId, value),
    });
  }

  reschedule(interview: Interview): Observable<Interview> {
    return this.open(interview.jobOfferId, {
      interview,
      proposedAt: interview.proposedAt,
      submit: (value) => this.api.rescheduleInterview(interview.id, value),
    });
  }

  /** Emits the saved interview, or nothing if the recruiter cancels. */
  private open(jobOfferId: string, data: InterviewDialogData): Observable<Interview> {
    return this.jobs.one(jobOfferId).pipe(
      map((job) => (job ? jobLocation(job) : '')),
      switchMap((defaultLocation) =>
        this.dialog
          .open<InterviewDialog, InterviewDialogData, Interview>(InterviewDialog, {
            data: { ...data, defaultLocation },
            width: '520px',
          })
          .afterClosed(),
      ),
      filter((saved): saved is Interview => !!saved),
    );
  }
}
