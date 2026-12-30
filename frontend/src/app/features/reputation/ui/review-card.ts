import { Component, input } from '@angular/core';
import { DatePipe } from '@angular/common';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { StatusBadge } from '@shared/ui';
import { CompanyReview, PublicReview, WORK_LINK_LABELS } from '../models/review.model';
import { CandidateName } from './candidate-name';
import { CompanyName } from './company-name';
import { StarRating } from './star-rating';

/**
 * One company review. Its author is "Anonymous", except for the agents and the admin. The private fields (note, dispute reason) are shown only if the backend
 * sent them, so the same card works for everybody. Buttons go between the tags:
 *   <app-review-card [review]="review"> <button>...</button> </app-review-card>
 */
@Component({
  selector: 'app-review-card',
  imports: [
    DatePipe,
    MatCardModule,
    MatIconModule,
    StatusBadge,
    CandidateName,
    CompanyName,
    StarRating,
  ],
  template: `
    @let r = review();
    <mat-card appearance="outlined">
      <mat-card-content>
        <div class="item-head">
          <span class="avatar" [class.avatar--known]="r.workLink" aria-hidden="true">
            <mat-icon>person</mat-icon>
          </span>
          <div class="who">
            <span class="who__name">
              @if (r.workLink) {
                @if (r.authorName) {
                  {{ r.authorName }}
                } @else {
                  <app-candidate-name [id]="r.authorKeycloakId!" />
                }
              } @else {
                Anonymous
              }
              @if (r.authorVerified) {
                <span class="verified"><mat-icon>verified</mat-icon> Verified employee</span>
              }
            </span>
            <span class="meta">
              @if (showCompany()) {
                <span>Company: <app-company-name [id]="r.recruiterId" /></span>
              }
              <span>{{ r.createdAt | date: 'mediumDate' }}</span>
            </span>
          </div>
          @if (showStatus() || r.status !== 'PUBLISHED') {
            <app-status-badge class="push-right" [status]="r.status" />
          }
        </div>
        <app-star-rating [value]="r.rating" />
        <p class="user-text">{{ r.comment }}</p>

        @if (showDetails() && r.workLink; as link) {
          <div class="note" [class.note--problem]="link === 'DID_NOT_START'">
            <strong>Did the author work there?</strong>{{ workLinks[link] }}
          </div>
        }
        @if (r.recruiterResponse) {
          <div class="note">
            <strong>Reply of the company, {{ r.respondedAt | date: 'mediumDate' }}</strong
            >{{ r.recruiterResponse }}
          </div>
        }
        @if (showDetails() && r.disputeReason) {
          <div class="note" [class.note--problem]="r.status === 'DISPUTED'">
            <strong>Contested by the company</strong>{{ r.disputeReason }}
          </div>
        }
        @if (showDetails() && r.moderationNote) {
          <div class="note"><strong>Note of the mediation agent</strong>{{ r.moderationNote }}</div>
        }
        <div class="item-actions"><ng-content /></div>
      </mat-card-content>
    </mat-card>
  `,
  styleUrl: '../reputation.scss',
  styles: `
    .avatar {
      display: grid;
      place-items: center;
      flex: none;
      width: 40px;
      height: 40px;
      border-radius: 50%;
      background: var(--mat-sys-surface-container-high);
      color: var(--mat-sys-on-surface-variant);
    }
    .avatar--known {
      background: var(--mat-sys-primary-container);
      color: var(--mat-sys-on-primary-container);
    }
    .who {
      display: flex;
      flex: 1;
      flex-direction: column;
      gap: 2px;
      min-width: 0;
    }
    .who__name {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 4px 8px;
      font: var(--mat-sys-title-small);
    }
    .verified {
      display: inline-flex;
      align-items: center;
      gap: 4px;
      padding: 2px 8px 2px 6px;
      border-radius: 999px;
      background: var(--app-success-container);
      color: var(--app-on-success-container);
      font: var(--mat-sys-label-small);
    }
    .verified mat-icon {
      width: 14px;
      height: 14px;
      font-size: 14px;
    }
    .item-actions:empty {
      display: none;
    }
  `,
})
export class ReviewCard {
  readonly review = input.required<PublicReview & Partial<CompanyReview>>();
  readonly showCompany = input(true);
  /** On the public page, every review is published: no need to say it. */
  readonly showStatus = input(true);

  /** false: hides the notes of the agent, even for an agent. */
  readonly showDetails = input(true);

  protected readonly workLinks = WORK_LINK_LABELS;
}
