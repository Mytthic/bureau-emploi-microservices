import { HttpClient, HttpContext } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { catchError, map, Observable, of } from 'rxjs';
import { ApiService, asList, ListOrPage } from '@core/api/api.service';
import { SKIP_ERROR_TOAST } from '@core/api/http-error.interceptor';
import { environment } from '@env';
import {
  JobOffer,
  JobCategory,
  JobCategoryRequest,
  JobMatch,
  JobOfferHistory,
  JobOfferRequest,
  Recruiter,
  RecruiterRequest,
} from '../models/job.model';

@Injectable({ providedIn: 'root' })
export class JobsApi {
  private readonly api = inject(ApiService);
  private readonly http = inject(HttpClient);
  private readonly quiet = { context: new HttpContext().set(SKIP_ERROR_TOAST, true) };

  /** The open offers. Public. */
  list(): Observable<JobOffer[]> {
    return this.api.get<ListOrPage<JobOffer>>('/api/jobs').pipe(map(asList));
  }

  /** One open offer (404 once it is closed). Public. The page shows the error itself. */
  one(id: string): Observable<JobOffer> {
    return this.http.get<JobOffer>(`${environment.apiUrl}/api/jobs/${id}`, this.quiet);
  }

  /** CANDIDAT: my skills compared with each open offer. Without an answer, the offers are still shown. */
  matches(): Observable<JobMatch[]> {
    return this.http
      .get<JobMatch[]>(`${environment.apiUrl}/api/jobs/matches`, this.quiet)
      .pipe(catchError(() => of([])));
  }

  mine(): Observable<JobOffer[]> {
    return this.api.get<ListOrPage<JobOffer>>('/api/jobs/mine').pipe(map(asList));
  }

  pendingOffers(): Observable<JobOffer[]> {
    return this.api.get<ListOrPage<JobOffer>>('/api/jobs/pending').pipe(map(asList));
  }

  createOffer(request: JobOfferRequest): Observable<JobOffer> {
    return this.api.post<JobOffer>('/api/jobs', request);
  }

  updateOffer(id: string, request: JobOfferRequest): Observable<JobOffer> {
    return this.api.patch<JobOffer>(`/api/jobs/${id}`, request);
  }

  submitOffer(id: string): Observable<JobOffer> {
    return this.api.post<JobOffer>(`/api/jobs/${id}/submit`);
  }

  approveOffer(id: string): Observable<JobOffer> {
    return this.api.post<JobOffer>(`/api/jobs/${id}/approve`);
  }

  rejectOffer(id: string, reason: string): Observable<JobOffer> {
    return this.api.post<JobOffer>(`/api/jobs/${id}/reject`, { reason });
  }

  publishOffer(id: string): Observable<JobOffer> {
    return this.api.post<JobOffer>(`/api/jobs/${id}/publish`);
  }

  closeOffer(id: string): Observable<JobOffer> {
    return this.api.post<JobOffer>(`/api/jobs/${id}/close`);
  }

  deleteOffer(id: string): Observable<void> {
    return this.api.delete<void>(`/api/jobs/${id}`);
  }

  history(id: string): Observable<JobOfferHistory[]> {
    return this.api.get<JobOfferHistory[]>(`/api/jobs/${id}/history`);
  }

  categories(): Observable<JobCategory[]> {
    return this.api.get<ListOrPage<JobCategory>>('/api/categories').pipe(map(asList));
  }

  createCategory(request: JobCategoryRequest): Observable<JobCategory> {
    return this.api.post<JobCategory>('/api/categories', request);
  }

  pendingRecruiters(): Observable<Recruiter[]> {
    return this.api.get<ListOrPage<Recruiter>>('/api/recruiters/pending').pipe(map(asList));
  }

  verifyRecruiter(id: string): Observable<Recruiter> {
    return this.api.post<Recruiter>(`/api/recruiters/${id}/verify`);
  }

  rejectRecruiter(id: string, reason: string): Observable<Recruiter> {
    return this.api.post<Recruiter>(`/api/recruiters/${id}/reject`, { reason });
  }

  /** 404 = no profile yet. The page handles it, so no error message is shown. */
  myRecruiterProfile(): Observable<Recruiter> {
    return this.http.get<Recruiter>(`${environment.apiUrl}/api/recruiters/me`, this.quiet);
  }

  saveRecruiterProfile(request: RecruiterRequest): Observable<Recruiter> {
    return this.api.post<Recruiter>('/api/recruiters/me', request);
  }
}
