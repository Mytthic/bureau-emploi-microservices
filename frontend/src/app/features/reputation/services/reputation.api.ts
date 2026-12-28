import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { ApiService, ListOrPage, asList } from '@core/api/api.service';
import { CompanyReview, ReviewStatus } from '../models/review.model';

/**
 * All calls to MS5 reputation-service, in one place.
 * Pages call these methods and never write URLs themselves.
 */
@Injectable({ providedIn: 'root' })
export class ReputationApi {
  private readonly api = inject(ApiService);

  /** CANDIDAT: the reviews I wrote. */
  myReviews(): Observable<CompanyReview[]> {
    return this.api.get<ListOrPage<CompanyReview>>('/api/reviews/me').pipe(map(asList));
  }

  /** AGENT_MEDIATION, ADMIN: reviews filtered by status (e.g. the ones to moderate). */
  reviewsByStatus(status: ReviewStatus): Observable<CompanyReview[]> {
    return this.api.get<ListOrPage<CompanyReview>>('/api/reviews', { status }).pipe(map(asList));
  }
}
