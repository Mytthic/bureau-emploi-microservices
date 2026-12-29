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
        message="Check that reputation-service (8085) and the gateway (8080) are running."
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
