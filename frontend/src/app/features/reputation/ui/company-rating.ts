import { DecimalPipe } from '@angular/common';
import { Component, computed, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CompanyRatings } from '../services/company-ratings';
import { StarRating } from './star-rating';

/**
 * The average of a company, with a link to its reviews. Nothing is shown without reviews.
 *   <app-company-rating [companyId]="offer.recruiterId" />
 */
@Component({
  selector: 'app-company-rating',
  imports: [DecimalPipe, RouterLink, StarRating],
  template: `
    @if (rating(); as r) {
      <a routerLink="/reputation/company-reviews" [queryParams]="{ company: companyId() }">
        <strong>{{ r.average | number: '1.1-1' }}</strong>
        <app-star-rating [value]="r.average" />
        {{ r.reviews }} {{ r.reviews === 1 ? 'review' : 'reviews' }}
      </a>
    }
  `,
  styles: `
    a {
      display: inline-flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 0 6px;
      margin-bottom: 12px;
      font: var(--mat-sys-body-medium);
    }
  `,
})
export class CompanyRatingLink {
  private readonly ratings = inject(CompanyRatings);
  readonly companyId = input.required<string>();
  protected readonly rating = computed(() => this.ratings.of(this.companyId()));

  constructor() {
    this.ratings.load();
  }
}
