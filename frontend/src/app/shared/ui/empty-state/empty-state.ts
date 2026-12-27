import { Component, input } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';

/**
 * What to show when a list is empty (or a page is not built yet).
 *
 *   <app-empty-state icon="inbox" title="No applications yet"
 *                    message="Applications you send will appear here." />
 */
@Component({
  selector: 'app-empty-state',
  imports: [MatIconModule],
  template: `
    <div class="empty-state">
      <mat-icon>{{ icon() }}</mat-icon>
      <h2>{{ title() }}</h2>
      @if (message()) {
        <p>{{ message() }}</p>
      }
      <ng-content />
    </div>
  `,
  styles: `
    .empty-state {
      text-align: center;
      padding: 48px 16px;
      color: var(--mat-sys-on-surface-variant);
    }
    mat-icon {
      width: 56px;
      height: 56px;
      font-size: 56px;
      color: var(--mat-sys-primary);
      opacity: 0.7;
    }
    h2 {
      margin: 12px 0 4px;
      font: var(--mat-sys-title-large);
      color: var(--mat-sys-on-surface);
    }
    p {
      margin: 0 auto 16px;
      max-width: 520px;
    }
  `,
})
export class EmptyState {
  readonly icon = input('inbox');
  readonly title = input.required<string>();
  readonly message = input<string>();
}
