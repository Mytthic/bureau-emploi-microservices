import { Component, computed, input } from '@angular/core';
import { DatePipe } from '@angular/common';
import { MatCardModule } from '@angular/material/card';
import { StatusBadge } from '@shared/ui';
import { Recommendation, RecommendationView } from '../models/recommendation.model';
import { CandidateName } from './candidate-name';

/** One recommendation (same idea as ReviewCard: buttons go between the tags). */
@Component({
  selector: 'app-recommendation-card',
  imports: [DatePipe, MatCardModule, StatusBadge, CandidateName],
  template: `
    @let r = recommendation();
    <mat-card appearance="outlined">
      <mat-card-content>
        <div class="item-head">
          <h2 class="item-title">{{ r.professionalRelationship }}</h2>
          @if (showStatus()) {
            <app-status-badge class="push-right" [status]="r.status" />
          }
        </div>
        <div class="meta">
          @if (showAuthor()) {
            <span>Written by {{ author() }}</span>
          }
          @if (showCandidate()) {
            <span>Candidate: <app-candidate-name [id]="r.candidateId" /></span>
          }
          <span>{{ r.createdAt | date: 'mediumDate' }}</span>
        </div>
        <p class="user-text">{{ r.content }}</p>

        @if (r.disputeReason) {
          <div class="note" [class.note--problem]="r.status === 'DISPUTED'">
            <strong>Contested by the candidate</strong>{{ r.disputeReason }}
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
export class RecommendationCard {
  readonly recommendation = input.required<RecommendationView & Partial<Recommendation>>();
  readonly showCandidate = input(true);
  /** Not needed on the ones I wrote. */
  readonly showAuthor = input(true);
  /** Not needed where only the approved ones are shown. */
  readonly showStatus = input(true);

  /** "Sarah Ben Ali, TechCorp" */
  protected readonly author = computed(() => {
    const { authorName, authorCompany } = this.recommendation();
    return [authorName ?? 'Name not available', authorCompany].filter(Boolean).join(', ');
  });
}
