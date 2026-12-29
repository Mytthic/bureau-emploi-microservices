import { HttpClient, HttpContext } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, map, of } from 'rxjs';
import { environment } from '@env';
import { ListOrPage, asList } from '@core/api/api.service';
import { SKIP_ERROR_TOAST } from '@core/api/http-error.interceptor';
import { JobOffer } from '../models/job-offer.model';

/**
 * Reads job offers from MS2 job-service (GET /api/jobs is public in the gateway).
 *
 * MS2 is not written yet, so these calls fail today (503). We use HttpClient with SKIP_ERROR_TOAST
 * (instead of ApiService) only to NOT show an error message on every page:
 * the result is simply "no offers" (null = MS2 not reachable).
 */
@Injectable({ providedIn: 'root' })
export class JobOffersApi {
  private readonly http = inject(HttpClient);
  private readonly quiet = { context: new HttpContext().set(SKIP_ERROR_TOAST, true) };

  /** All job offers, or null if MS2 does not answer yet. */
  list(): Observable<JobOffer[] | null> {
    return this.http.get<ListOrPage<JobOffer>>(`${environment.apiUrl}/api/jobs`, this.quiet).pipe(
      map((response) => asList(response)),
      catchError(() => of(null)),
    );
  }

  /** One job offer, or null if it cannot be read (MS2 down, unknown id). */
  one(id: string): Observable<JobOffer | null> {
    return this.http
      .get<JobOffer>(`${environment.apiUrl}/api/jobs/${id}`, this.quiet)
      .pipe(catchError(() => of(null)));
  }
}
