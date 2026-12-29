import { WritableSignal, computed, signal } from '@angular/core';
import { Observable, Subscription } from 'rxjs';

/**
 * The "loading / failed / data" signals that every page needs, in one small class.
 *
 *   protected readonly reviews = new Loader<CompanyReview[]>([]);
 *   load() { this.reviews.load(this.api.myReviews()); }
 *
 * In the template: <app-load-area> shows loading and failed, then use reviews.data().
 */
export class Loader<T> {
  readonly data: WritableSignal<T>;
  readonly loading = signal(false);
  readonly failed = signal(false);
  /** True when the data can be shown. */
  readonly ready = computed(() => !this.loading() && !this.failed());
  private current?: Subscription;

  constructor(initial: T) {
    this.data = signal(initial);
  }

  load(request: Observable<T>): void {
    this.current?.unsubscribe(); // a newer request replaces the one still running
    this.loading.set(true);
    this.failed.set(false);
    this.current = request.subscribe({
      next: (value) => {
        this.data.set(value);
        this.loading.set(false);
      },
      // The error message is already shown by the HTTP error interceptor.
      error: () => {
        this.failed.set(true);
        this.loading.set(false);
      },
    });
  }
}
