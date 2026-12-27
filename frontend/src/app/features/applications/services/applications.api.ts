import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { environment } from '@env';
import { Observable, map } from 'rxjs';
import { ApiService, ListOrPage, asList } from '@core/api/api.service';
import {
  Application,
  ApplicationHistory,
  ApplicationRequest,
  ApplicationStatus,
  Evaluation,
  Interview,
  InterviewMode,
  Recommendation,
} from '../models/application.model';

/**
 * All calls to MS3 application-service, in one place (through the gateway, token added automatically).
 * Pages call these methods and never write URLs themselves.
 */
@Injectable({ providedIn: 'root' })
export class ApplicationsApi {
  private readonly api = inject(ApiService);
  private readonly http = inject(HttpClient);

  // ---------------------------------------------------------------- candidate

  /** CANDIDAT: apply to a job offer. */
  apply(body: ApplicationRequest): Observable<Application> {
    return this.api.post<Application>('/api/applications', body);
  }

  /** CANDIDAT: apply with the CV as a PDF (multipart/form-data). */
  applyWithCv(jobOfferId: string, cv: File, coverLetter?: string | null): Observable<Application> {
    const form = new FormData();
    form.append('jobOfferId', jobOfferId);
    if (coverLetter) form.append('coverLetter', coverLetter);
    form.append('cv', cv, cv.name);
    return this.api.post<Application>('/api/applications', form);
  }

  /** CANDIDAT: new cover letter and, optionally, a new PDF CV. */
  updateWithCv(id: string, coverLetter: string | null, cv?: File | null): Observable<Application> {
    const form = new FormData();
    if (coverLetter) form.append('coverLetter', coverLetter);
    if (cv) form.append('cv', cv, cv.name);
    return this.api.put<Application>(`/api/applications/${id}`, form);
  }

  /**
   * The CV PDF as a file (candidate, recruiter of the offer, admin).
   * HttpClient is used here because ApiService only reads JSON; the token is still added
   * (the URL goes to the gateway) and errors are still shown by the interceptor.
   */
  cv(id: string): Observable<Blob> {
    return this.http.get(`${environment.apiUrl}/api/applications/${id}/cv`, { responseType: 'blob' });
  }

  /** CANDIDAT: ask the recruiter for another date. */
  requestReschedule(interviewId: string, body: { reason?: string | null; proposedAt?: string | null }): Observable<Interview> {
    return this.api.post<Interview>(`/api/interviews/${interviewId}/reschedule-request`, body);
  }

  /** CANDIDAT: my applications, newest first. */
  mine(): Observable<Application[]> {
    return this.api.get<ListOrPage<Application>>('/api/applications/me').pipe(map(asList));
  }

  /** CANDIDAT: change the CV and cover letter (only while SUBMITTED). */
  update(id: string, body: ApplicationRequest): Observable<Application> {
    return this.api.put<Application>(`/api/applications/${id}`, body);
  }

  /** CANDIDAT: delete my application (except once ACCEPTED): it disappears for everybody. */
  deleteMine(id: string): Observable<void> {
    return this.api.delete<void>(`/api/applications/${id}`);
  }

  /** CANDIDAT: withdraw my application (before a final decision). Kept for the API, the pages use deleteMine. */
  withdraw(id: string, reason?: string): Observable<Application> {
    return this.api.post<Application>(`/api/applications/${id}/withdraw`, { reason: reason || null });
  }

  /** CANDIDAT: confirm an interview. */
  confirmInterview(interviewId: string): Observable<Interview> {
    return this.api.post<Interview>(`/api/interviews/${interviewId}/confirm`);
  }

  // ---------------------------------------------------------------- recruiter

  /** RECRUTEUR: every application in progress or accepted on my job offers (warned ones are hidden). */
  received(): Observable<Application[]> {
    return this.api.get<ListOrPage<Application>>('/api/applications/received').pipe(map(asList));
  }

  /** RECRUTEUR (owner of the offer), ADMIN: applications to one job offer. */
  byJobOffer(jobOfferId: string): Observable<Application[]> {
    return this.api.get<ListOrPage<Application>>(`/api/applications/job/${jobOfferId}`).pipe(map(asList));
  }

  /** RECRUTEUR: move the application forward, or reject it. */
  changeStatus(id: string, status: ApplicationStatus, comment?: string): Observable<Application> {
    return this.api.patch<Application>(`/api/applications/${id}/status`, { status, comment: comment || null });
  }

  /** RECRUTEUR: plan an interview. scheduledAt = "2026-12-30T10:00:00" (local time). */
  scheduleInterview(
    applicationId: string,
    body: {
      scheduledAt: string;
      durationMinutes: number;
      mode: InterviewMode;
      meetingLink?: string | null;
      location?: string | null;
    },
  ): Observable<Interview> {
    return this.api.post<Interview>(`/api/applications/${applicationId}/interviews`, body);
  }

  rescheduleInterview(
    interviewId: string,
    body: {
      scheduledAt: string;
      durationMinutes?: number;
      mode?: InterviewMode;
      meetingLink?: string | null;
      location?: string | null;
    },
  ): Observable<Interview> {
    return this.api.patch<Interview>(`/api/interviews/${interviewId}/reschedule`, body);
  }

  /** RECRUTEUR of the offer, or the CANDIDAT of the application. */
  cancelInterview(interviewId: string): Observable<Interview> {
    return this.api.post<Interview>(`/api/interviews/${interviewId}/cancel`);
  }

  completeInterview(interviewId: string): Observable<Interview> {
    return this.api.post<Interview>(`/api/interviews/${interviewId}/complete`);
  }

  evaluate(
    interviewId: string,
    body: { score: number; feedback?: string | null; recommendation: Recommendation },
  ): Observable<Evaluation> {
    return this.api.post<Evaluation>(`/api/interviews/${interviewId}/evaluation`, body);
  }

  updateEvaluation(
    interviewId: string,
    body: { score: number; feedback?: string | null; recommendation: Recommendation },
  ): Observable<Evaluation> {
    return this.api.put<Evaluation>(`/api/interviews/${interviewId}/evaluation`, body);
  }

  /** RECRUTEUR (owner), ADMIN. */
  evaluation(interviewId: string): Observable<Evaluation> {
    return this.api.get<Evaluation>(`/api/interviews/${interviewId}/evaluation`);
  }

  // ---------------------------------------------------------------- admin

  /** ADMIN: every application, optionally one status. */
  all(status?: ApplicationStatus | null): Observable<Application[]> {
    return this.api.get<ListOrPage<Application>>('/api/applications', { status }).pipe(map(asList));
  }

  /** ADMIN: put a warning (the recruiter no longer sees the application). */
  warn(id: string, reason: string): Observable<Application> {
    return this.api.post<Application>(`/api/applications/${id}/warning`, { reason });
  }

  /** ADMIN: lift the warning (the recruiter sees the application again). */
  liftWarning(id: string): Observable<Application> {
    return this.api.delete<Application>(`/api/applications/${id}/warning`);
  }

  // ---------------------------------------------------------------- shared (candidate, recruiter, admin)

  one(id: string): Observable<Application> {
    return this.api.get<Application>(`/api/applications/${id}`);
  }

  history(id: string): Observable<ApplicationHistory[]> {
    return this.api.get<ListOrPage<ApplicationHistory>>(`/api/applications/${id}/history`).pipe(map(asList));
  }

  interviews(applicationId: string): Observable<Interview[]> {
    return this.api
      .get<ListOrPage<Interview>>(`/api/applications/${applicationId}/interviews`)
      .pipe(map(asList));
  }
}
