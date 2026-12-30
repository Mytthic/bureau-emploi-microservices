import { Component, input } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';

/**
 * The title block at the top of EVERY page, so all pages start the same way.
 *
 *   <app-page-header title="Job offers" subtitle="All open offers" icon="work">
 *     <button matButton="filled">New offer</button>   <!-- optional buttons on the right -->
 *   </app-page-header>
 */
@Component({
  selector: 'app-page-header',
  imports: [MatIconModule],
  template: `
    <header class="page-header">
      @if (icon()) {
        <div class="page-header__icon">
          <mat-icon>{{ icon() }}</mat-icon>
        </div>
      }
      <div class="page-header__text">
        <h1>{{ title() }}</h1>
        @if (subtitle()) {
          <p>{{ subtitle() }}</p>
        }
      </div>
      <div class="page-header__actions"><ng-content /></div>
    </header>
  `,
  styles: `
    .page-header {
      display: flex;
      align-items: center;
      gap: 16px;
      flex-wrap: wrap;
      margin-bottom: 24px;
    }
    .page-header__icon {
      display: grid;
      place-items: center;
      width: 48px;
      height: 48px;
      border-radius: 12px;
      background: var(--mat-sys-primary-container);
      color: var(--mat-sys-on-primary-container);
    }
    .page-header__text {
      flex: 1;
      min-width: 200px;
    }
    h1 {
      margin: 0;
      font: var(--mat-sys-headline-small);
      font-weight: 650;
      letter-spacing: -0.01em;
    }
    p {
      margin: 4px 0 0;
      color: var(--mat-sys-on-surface-variant);
    }
    .page-header__actions {
      display: flex;
      flex-wrap: wrap;
      gap: 8px;
    }
  `,
})
export class PageHeader {
  readonly title = input.required<string>();
  readonly subtitle = input<string>();
  readonly icon = input<string>();
}
