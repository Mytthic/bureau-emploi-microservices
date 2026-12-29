import { inject, Injectable } from '@angular/core';
import { map, Observable } from 'rxjs';
import { ApiService, asList, ListOrPage } from '@core/api/api.service';
import {
  JobOffer,
  JobCategory,
  JobCategoryRequest,
  JobOfferHistory,
  JobOfferRequest,
  Recruiter,
  RecruiterRequest,
} from '../models/job.model';

@Injectable({ providedIn: 'root' })
export class JobsApi {
  private readonly api = inject(ApiService);

  list(title?: string, location?: string, categoryId?: string): Observable<JobOffer[]> {
    return this.api
      .get<ListOrPage<JobOffer>>('/api/jobs', { title, location, categoryId })
      .pipe(map(asList));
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

  rejectRecruiter(id: string): Observable<Recruiter> {
    return this.api.post<Recruiter>(`/api/recruiters/${id}/reject`);
  }

  myRecruiterProfile(): Observable<Recruiter> {
    return this.api.get<Recruiter>('/api/recruiters/me');
  }

  saveRecruiterProfile(request: RecruiterRequest): Observable<Recruiter> {
    return this.api.post<Recruiter>('/api/recruiters/me', request);
  }
}
