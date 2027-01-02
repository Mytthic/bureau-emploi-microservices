import { Component, input } from '@angular/core';
import { Params, RouterLink } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';

/**
 * A card with an icon, a number and the page behind it. Put several of them in a "card-grid":
 *   <app-number-card icon="reviews" title="Reviews to check" text="New reviews" [count]="3" route="/..." />
 */
@Component({
  selector: 'app-number-card',
  imports: [RouterLink, MatCardModule, MatIconModule],
  template: `
    <a [routerLink]="route()" [queryParams]="params()">
      <mat-card appearance="outlined">
        <mat-card-content>
          <div class="top">
            <mat-icon>{{ icon() }}</mat-icon>
            @if (count() !== undefined) {
              <span class="count" [class.is-zero]="count() === 0">{{ count() }}</span>
            }
          </div>
          <h2>{{ title() }}</h2>
          <p>{{ text() }}</p>
        </mat-card-content>
      </mat-card>
    </a>
  `,
  styleUrl: './number-card.scss',
})
export class NumberCard {
  readonly icon = input.required<string>();
  readonly title = input.required<string>();
  readonly text = input('');
  readonly route = input.required<string>();
  readonly params = input<Params>();
  /** Nothing is shown without a number. 0 is grey. */
  readonly count = input<number | string>();
}
