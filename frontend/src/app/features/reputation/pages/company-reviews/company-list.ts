import { DecimalPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { EmptyState, LoadingState } from '@shared/ui';
import { Companies } from '../../services/companies';
import { CompanyRatings } from '../../services/company-ratings';
import { StarRating } from '../../ui';

/** All the verified companies with their rating, the best rated first. A click opens the reviews. */
@Component({
  selector: 'app-company-list',
  imports: [
    DecimalPipe,
    FormsModule,
    RouterLink,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    EmptyState,
    LoadingState,
    StarRating,
  ],
  template: `
    <div class="search-row">
      <mat-form-field subscriptSizing="dynamic">
        <mat-label>Search a company or a sector</mat-label>
        <mat-icon matPrefix>search</mat-icon>
        <input
          matInput
          autocomplete="off"
          [ngModel]="search()"
          (ngModelChange)="search.set($event)"
        />
      </mat-form-field>
    </div>

    @if (companies.loading()) {
      <app-loading-state />
    } @else if (found().length === 0) {
      <app-empty-state
        icon="apartment"
        [title]="search() ? 'No company matches your search' : 'No company to show'"
        [message]="search() ? 'Try another name.' : 'Come back later.'"
      />
    } @else {
      <div class="companies">
        @for (company of found(); track company.recruiterId) {
          <a
            class="company"
            routerLink="/reputation/company-reviews"
            [queryParams]="{ company: company.recruiterId }"
          >
            <span class="item-title">{{ company.companyName }}</span>
            <span class="meta">{{ company.companySector }}</span>
            @if (company.rating; as r) {
              <span class="rating">
                <strong>{{ r.average | number: '1.1-1' }}</strong>
                <app-star-rating [value]="r.average" />
                {{ r.reviews }} {{ r.reviews === 1 ? 'review' : 'reviews' }}
              </span>
            } @else if (ratings.loaded()) {
              <span class="rating hint">No reviews yet</span>
            }
          </a>
        }
      </div>
    }
  `,
  styleUrl: '../../reputation.scss',
  styles: `
    .companies {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(min(300px, 100%), 1fr));
      gap: 16px;
    }
    .company {
      display: flex;
      flex-direction: column;
      gap: 4px;
      padding: 16px;
      border: 1px solid var(--mat-sys-outline-variant);
      border-radius: 12px;
      color: inherit;
      text-decoration: none;
    }
    .company:hover,
    .company:focus-visible {
      border-color: var(--mat-sys-primary);
      background: var(--mat-sys-surface-container-low);
    }
    .rating {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 0 6px;
      margin-top: 8px;
      font: var(--mat-sys-body-medium);
    }
  `,
})
export class CompanyList {
  protected readonly companies = inject(Companies);
  protected readonly ratings = inject(CompanyRatings);
  protected readonly search = signal('');

  protected readonly found = computed(() => {
    const text = this.search().trim().toLowerCase();
    return this.companies
      .list()
      .filter((c) => `${c.companyName} ${c.companySector ?? ''}`.toLowerCase().includes(text))
      .map((c) => ({ ...c, rating: this.ratings.of(c.recruiterId) }))
      .sort(
        (a, b) =>
          (b.rating?.average ?? 0) - (a.rating?.average ?? 0) ||
          (b.rating?.reviews ?? 0) - (a.rating?.reviews ?? 0) ||
          a.companyName.localeCompare(b.companyName),
      );
  });

  constructor() {
    this.companies.load();
    this.ratings.load();
  }
}
