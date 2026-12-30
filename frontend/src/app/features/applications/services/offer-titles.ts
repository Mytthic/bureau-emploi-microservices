import { Injectable, inject, signal } from '@angular/core';
import { ApiService } from '@core/api/api.service';

/** Title and company of one job offer (Java record JobOfferSummary of MS2). */
export interface JobOfferSummary {
  id: string;
  title: string;
  companyName: string;
  /** false = closed: its page can no longer be read. */
  open: boolean;
}

/**
 * The titles of the job offers, asked to MS2 (job-service): MS3 only stores the id of the offer,
 * and an id is never shown on screen. Used by <app-offer-title>.
 */
@Injectable({ providedIn: 'root' })
export class OfferTitles {
  private readonly api = inject(ApiService);

  private readonly offers = signal<Record<string, JobOfferSummary>>({});
  readonly loading = signal(false);

  /** Called by the pages when they know the offers they show. Only asks for the new ones. */
  load(ids: string[]): void {
    const missing = [...new Set(ids)].filter((id) => !this.offers()[id]);
    if (missing.length === 0) return;
    this.loading.set(true);
    this.api.get<JobOfferSummary[]>('/api/jobs/summaries', { ids: missing.join(',') }).subscribe({
      next: (found) => {
        this.offers.update((known) => ({
          ...known,
          ...Object.fromEntries(found.map((o) => [o.id, o])),
        }));
        this.loading.set(false);
      },
      error: () => this.loading.set(false), // the message is shown by the HTTP error interceptor
    });
  }

  /** undefined = not loaded yet, or MS2 does not know this offer. */
  of(id: string): JobOfferSummary | undefined {
    return this.offers()[id];
  }
}
