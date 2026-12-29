import { Component, input } from '@angular/core';
import { DatePipe } from '@angular/common';
import { MatCardModule } from '@angular/material/card';
import { StatusBadge } from '@shared/ui';
import { CompanyReview, PublicReview } from '../models/review.model';
import { CompanyName } from './company-name';
import { StarRating } from './star-rating';

/**
 * One company review. The private fields (note, dispute reason) are shown only if the backend
 * sent them, so the same card works for everybody. Buttons go between the tags:
 *   <app-review-card [review]="review"> <button>...</button> </app-review-card>
 */
@Component({
  selector: 'app-review-card',
  imports: [DatePipe, MatCardModule, StatusBadge, CompanyName, StarRating],
  template: `
    @let r = review();
    <mat-card appearance="outlined">
      <mat-card-content>
        <div class="item-head">
          <app-star-rating [value]="r.rating" />
          <app-status-badge class="push-right" [status]="r.status" />
        </div>
        <div class="meta">
          @if (showCompany()) {
            <span>Company: <app-company-name [id]="r.recruiterId" /></span>
          }
          <span>{{ r.createdAt | date: 'mediumDate' }}</span>
          @if (r.authorVerified) {
            <span>Verified employee</span>
          }
        </div>
        <p class="user-text">{{ r.comment }}</p>

        @if (r.recruiterResponse) {
          <div class="note">
            <strong>Reply of the company, {{ r.respondedAt | date: 'mediumDate' }}</strong
            >{{ r.recruiterResponse }}
          </div>
        }
        @if (r.disputeReason) {
          <div class="note" [class.note--problem]="r.status === 'DISPUTED'">
            <strong>Contested by the company</strong>{{ r.disputeReason }}
          </div>
        }
        @if (r.moderationNote) {
          <div class="note"><strong>Note of the mediation agent</strong>{{ r.moderationNote }}</div>
        }
        <div class="item-actions"><ng-content /></div>
      </mat-card-content>
    </mat-card>
  `,
  styleUrl: '../reputation.scss',
  styles: `
    .item-actions:empty {
      display: none;
    }
  `,
})
export class ReviewCard {
  readonly review = input.required<PublicReview & Partial<CompanyReview>>();
  readonly showCompany = input(true);
}
