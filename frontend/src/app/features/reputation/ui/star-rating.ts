import { Component, computed, input, output } from '@angular/core';
import { MatIconButton } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';

/**
 * A rating from 1 to 5.
 *   <app-star-rating [value]="review.rating" />                                 -> just shows it
 *   <app-star-rating [value]="rating" editable (valueChange)="rating = $event" /> -> can be clicked
 */
@Component({
  selector: 'app-star-rating',
  imports: [MatIconButton, MatIconModule],
  template: `
    @if (editable()) {
      <div role="radiogroup" aria-label="Rating">
        @for (star of [1, 2, 3, 4, 5]; track star) {
          <button
            matIconButton
            type="button"
            role="radio"
            [attr.aria-checked]="value() === star"
            [attr.aria-label]="star === 1 ? '1 star' : star + ' stars'"
            (click)="valueChange.emit(star)"
          >
            <mat-icon [class.is-full]="star <= value()">star</mat-icon>
          </button>
        }
      </div>
    } @else {
      <span class="stars" role="img" [attr.aria-label]="value() + ' out of 5'">{{ text() }}</span>
    }
  `,
  styles: `
    .stars {
      color: var(--app-warning);
      letter-spacing: 2px;
      white-space: nowrap;
    }
    mat-icon {
      color: var(--mat-sys-outline);
    }
    .is-full {
      color: var(--app-warning);
      font-variation-settings: 'FILL' 1;
    }
  `,
})
export class StarRating {
  readonly value = input.required<number>();
  readonly editable = input(false, { transform: (v: boolean | '') => v === '' || v });
  readonly valueChange = output<number>();

  /** 4 -> "★★★★☆" */
  protected readonly text = computed(() => {
    const full = Math.max(0, Math.min(5, Math.round(this.value())));
    return '★'.repeat(full) + '☆'.repeat(5 - full);
  });
}
