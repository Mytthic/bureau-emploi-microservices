import { Component, input, model } from '@angular/core';
import { MatChipsModule } from '@angular/material/chips';

export interface FilterOption {
  value: string;
  label: string;
  count?: number;
}

/**
 * A row of chips to filter a list. One chip is always selected.
 *   <app-status-filter [options]="options()" [(value)]="filter" />
 */
@Component({
  selector: 'app-status-filter',
  imports: [MatChipsModule],
  template: `
    <mat-chip-listbox
      aria-label="Filter by status"
      [value]="value()"
      (change)="value.set($event.value)"
      hideSingleSelectionIndicator
      required
    >
      @for (option of options(); track option.value) {
        <mat-chip-option [value]="option.value" [selectable]="true">
          {{ option.label }}
          @if (option.count !== undefined) {
            ({{ option.count }})
          }
        </mat-chip-option>
      }
    </mat-chip-listbox>
  `,
  styles: `
    :host {
      display: block;
      margin-bottom: 16px;
    }
  `,
})
export class StatusFilter {
  readonly options = input.required<FilterOption[]>();
  readonly value = model.required<string>();
}
