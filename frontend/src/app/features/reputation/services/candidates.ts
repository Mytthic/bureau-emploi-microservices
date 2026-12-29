import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { ApiService } from '@core/api/api.service';

/** The name of one candidate (Java record CandidateName of MS1). */
export interface Candidate {
  /** The Keycloak id of the candidate: the id stored by MS5. Never shown on screen. */
  userId: string;
  fullName: string;
  city: string | null;
}

/** MS1 answers for 100 candidates at most in one call. */
const MAX_IDS = 100;

/**
 * The names of the candidates, asked to MS1 (candidate-service), so that MS5 can show and ask for
 * NAMES, not ids. A name is asked only once and shared by all the pages.
 */
@Injectable({ providedIn: 'root' })
export class Candidates {
  private readonly api = inject(ApiService);

  private readonly known = signal<Record<string, Candidate>>({});
  /** Number of calls in progress. */
  private readonly calls = signal(0);
  readonly loading = computed(() => this.calls() > 0);

  /** The names asked by the components of the page, sent together in one call. */
  private waiting = new Set<string>();

  /** Called by <app-candidate-name>. */
  load(id: string): void {
    if (!id || this.known()[id]) return;
    if (this.waiting.size === 0) {
      this.calls.update((n) => n + 1);
      setTimeout(() => this.send());
    }
    this.waiting.add(id);
  }

  /** The candidates with these letters in their name (at least 2 letters). */
  search(name: string): Observable<Candidate[]> {
    return this.api
      .get<Candidate[]>('/api/candidates/search', { name })
      .pipe(tap((found) => this.remember(found)));
  }

  /** undefined = not loaded yet, or this person has no candidate profile in MS1. */
  of(id: string): Candidate | undefined {
    return this.known()[id];
  }

  nameOf(id: string): string | undefined {
    return this.of(id)?.fullName;
  }

  private send(): void {
    const ids = [...this.waiting];
    this.waiting = new Set();
    for (let i = 0; i < ids.length; i += MAX_IDS) {
      if (i > 0) this.calls.update((n) => n + 1);
      this.api
        .get<Candidate[]>('/api/candidates/names', { ids: ids.slice(i, i + MAX_IDS).join(',') })
        .subscribe({
          next: (found) => {
            this.remember(found);
            this.calls.update((n) => n - 1);
          },
          // the message is shown by the HTTP error interceptor
          error: () => this.calls.update((n) => n - 1),
        });
    }
  }

  private remember(found: Candidate[]): void {
    this.known.update((known) => ({
      ...known,
      ...Object.fromEntries(found.map((candidate) => [candidate.userId, candidate])),
    }));
  }
}
