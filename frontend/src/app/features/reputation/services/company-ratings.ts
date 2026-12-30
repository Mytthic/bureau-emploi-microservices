import { HttpClient, HttpContext } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { SKIP_ERROR_TOAST } from '@core/api/http-error.interceptor';
import { environment } from '@env';
import { CompanyRating } from '../models/review.model';

const ONE_MINUTE = 60_000;

/**
 * The average of the reviews of every company, shown on the job offers. One call for all the offers.
 * It is only an extra on these pages: if MS5 does not answer, they simply do not show it.
 */
@Injectable({ providedIn: 'root' })
export class CompanyRatings {
  private readonly http = inject(HttpClient);
  private loadedAt = 0;

  private readonly list = signal<CompanyRating[]>([]);
  /** false while MS5 has not answered: a page must not say "No reviews yet" by mistake. */
  readonly loaded = signal(false);
  private readonly ratings = computed(() => new Map(this.list().map((r) => [r.recruiterId, r])));

  load(): void {
    if (Date.now() - this.loadedAt < ONE_MINUTE) return;
    this.loadedAt = Date.now();
    this.http
      .get<CompanyRating[]>(`${environment.apiUrl}/api/reviews/ratings`, {
        context: new HttpContext().set(SKIP_ERROR_TOAST, true),
      })
      .subscribe({
        next: (list) => {
          this.list.set(list);
          this.loaded.set(true);
        },
        error: () => {
          this.list.set([]);
          this.loaded.set(false);
        },
      });
  }

  of(recruiterId: string): CompanyRating | undefined {
    return this.ratings().get(recruiterId);
  }
}
