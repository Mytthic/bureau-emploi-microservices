import { Injectable, computed, inject, signal } from '@angular/core';
import { ApiService, ListOrPage, asList } from '@core/api/api.service';

/** One verified company (Java record CompanyResponse of MS2). */
export interface Company {
  /** The Keycloak id of its recruiter: the id stored by MS5. Never shown on screen. */
  recruiterId: string;
  companyName: string;
  companySector: string;
}

const ONE_MINUTE = 60_000;

/**
 * The verified companies of MS2 (job-service), so that MS5 can show and ask for NAMES, not ids.
 * The list is loaded once and shared by all the pages; it is read again after one minute.
 */
@Injectable({ providedIn: 'root' })
export class Companies {
  private readonly api = inject(ApiService);
  private loadedAt = 0;

  readonly list = signal<Company[]>([]);
  readonly loading = signal(false);
  private readonly names = computed(
    () => new Map(this.list().map((company) => [company.recruiterId, company.companyName])),
  );

  /** Called by every component that needs a name. It only calls MS2 when it is necessary. */
  load(): void {
    if (this.loading() || Date.now() - this.loadedAt < ONE_MINUTE) return;
    this.loadedAt = Date.now(); // also after an error, to show its message only once
    this.loading.set(true);
    this.api.get<ListOrPage<Company>>('/api/recruiters/companies').subscribe({
      next: (companies) => {
        this.list.set(asList(companies));
        this.loading.set(false);
      },
      error: () => this.loading.set(false), // the message is shown by the HTTP error interceptor
    });
  }

  nameOf(recruiterId: string): string | undefined {
    return this.names().get(recruiterId);
  }
}
