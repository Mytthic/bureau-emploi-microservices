import { Component, input, output } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { EmptyState, LoadingState } from '@shared/ui';
import { Loader } from '../services/loader';

/**
 * Shows the spinner or the "could not load" message of a Loader. Your content comes after it:
 *   <app-load-area [loader]="reviews" (retry)="load()" />
 *   @if (reviews.ready()) { ...the list... }
 */
@Component({
  selector: 'app-load-area',
  imports: [MatButtonModule, EmptyState, LoadingState],
  template: `
    @if (loader().loading()) {
      <app-loading-state />
    } @else if (loader().failed()) {
      <app-empty-state
        icon="cloud_off"
        title="Could not load the data"
        message="The service is not available right now. Try again in a moment."
      >
        <button matButton="filled" (click)="retry.emit()">Try again</button>
      </app-empty-state>
    }
  `,
})
export class LoadArea {
  readonly loader = input.required<Loader<unknown>>();
  readonly retry = output<void>();
}
