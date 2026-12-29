import { Component, computed, inject, input } from '@angular/core';
import { OfferTitles } from '../../services/offer-titles';

/** The title and the company of a job offer, from its id: <app-offer-title [id]="a.jobOfferId" /> */
@Component({
  selector: 'app-offer-title',
  template: `
    @if (offer(); as o) {
      <span>{{ o.title }}</span>
      <span class="company">{{ o.companyName }}</span>
    } @else {
      <span class="company">{{ titles.loading() ? 'Loading...' : 'Title not available' }}</span>
    }
  `,
  styles: `
    :host {
      display: flex;
      flex-direction: column;
    }
    .company {
      color: var(--mat-sys-on-surface-variant);
      font: var(--mat-sys-body-small);
    }
  `,
})
export class OfferTitle {
  protected readonly titles = inject(OfferTitles);
  readonly id = input.required<string>();

  protected readonly offer = computed(() => this.titles.of(this.id()));
}
