import { Component, computed, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { JobOffer, contractLabel, publishedText, salaryText } from '../../models/job.model';
import { CompanyLogo } from '../company-logo/company-logo';

/** The 3 newest job offers, for the home page. Nothing is shown without offers. */
@Component({
  selector: 'app-latest-offers',
  imports: [RouterLink, MatButtonModule, MatCardModule, CompanyLogo],
  template: `
    @if (latest().length) {
      <div class="heading">
        <h2>Latest job offers</h2>
        <a matButton routerLink="/jobs">See all the offers</a>
      </div>
      <div class="offers">
        @for (offer of latest(); track offer.id) {
          <a [routerLink]="['/jobs', offer.id]">
            <mat-card appearance="outlined">
              <mat-card-content>
                <div class="top">
                  <app-company-logo [company]="offer.companyName" />
                  <div>
                    <h3>{{ offer.title }}</h3>
                    <span>{{ offer.companyName }}</span>
                  </div>
                </div>
                <p>{{ offer.location }} · {{ contractLabel(offer.contractType) }}</p>
                <p>{{ salaryText(offer) }}</p>
                <p class="date">{{ publishedText(offer.publishedAt) }}</p>
              </mat-card-content>
            </mat-card>
          </a>
        }
      </div>
    }
  `,
  styles: `
    .heading {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      justify-content: space-between;
      margin-bottom: 12px;
    }
    h2 {
      margin: 0;
      font: var(--mat-sys-title-large);
      font-weight: 650;
    }
    .offers {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(min(300px, 100%), 1fr));
      gap: 16px;
      margin-bottom: 40px;
    }
    .offers a {
      color: inherit;
      text-decoration: none;
    }
    mat-card {
      height: 100%;
      transition: border-color 150ms;
    }
    a:hover mat-card,
    a:focus-visible mat-card {
      border-color: var(--mat-sys-primary);
    }
    .top {
      display: flex;
      gap: 12px;
      margin-bottom: 12px;
    }
    h3 {
      margin: 0;
      font: var(--mat-sys-title-medium);
      overflow-wrap: anywhere;
    }
    p,
    span {
      margin: 4px 0 0;
      color: var(--mat-sys-on-surface-variant);
      font: var(--mat-sys-body-medium);
    }
    .date {
      font: var(--mat-sys-body-small);
    }
  `,
})
export class LatestOffers {
  readonly offers = input.required<JobOffer[]>();
  protected readonly latest = computed(() =>
    [...this.offers()]
      .sort((a, b) => (b.publishedAt ?? '').localeCompare(a.publishedAt ?? ''))
      .slice(0, 3),
  );
  protected readonly contractLabel = contractLabel;
  protected readonly salaryText = salaryText;
  protected readonly publishedText = publishedText;
}
