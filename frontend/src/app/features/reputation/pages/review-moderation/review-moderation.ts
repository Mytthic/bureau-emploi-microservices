import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { AuthService } from '@core/auth/auth.service';
import { Role } from '@core/auth/roles';
import { NotificationService } from '@shared/services/notification.service';
import { EmptyState, PageHeader } from '@shared/ui';
import { CompanyReview, WORK_LINK_LABELS } from '../../models/review.model';
import { ALL, TO_CHECK, matches, withCounts } from '../../services/filters';
import { Loader } from '../../services/loader';
import { ReputationApi } from '../../services/reputation.api';
import { FormDialogService, LoadArea, ReviewCard, StatusFilter } from '../../ui';

/** AGENT_MEDIATION: publish or reject the reviews. ADMIN: read only. */
@Component({
  selector: 'app-review-moderation',
  imports: [MatButtonModule, PageHeader, EmptyState, LoadArea, ReviewCard, StatusFilter],
  template: `
    <app-page-header
      title="Check the reviews"
      subtitle="A review is public only after you checked that its author worked there"
      icon="reviews"
    />
    <app-load-area [loader]="reviews" (retry)="load()" />
    @if (reviews.ready()) {
      <app-status-filter [options]="options()" [(value)]="filter" />
      <div class="stack">
        @for (review of visible(); track review.id) {
          <app-review-card [review]="review">
            @if (isAgent && (review.status === 'PENDING' || review.status === 'DISPUTED')) {
              <button matButton (click)="reject(review)">Reject</button>
              <button matButton="filled" (click)="publish(review)">
                {{ review.status === 'DISPUTED' ? 'Keep it published' : 'Publish' }}
              </button>
            }
          </app-review-card>
        } @empty {
          <app-empty-state icon="task_alt" title="Nothing here" message="No review to show." />
        }
      </div>
    }
  `,
  styleUrl: '../../reputation.scss',
})
export class ReviewModerationPage implements OnInit {
  private readonly api = inject(ReputationApi);
  private readonly forms = inject(FormDialogService);
  private readonly notify = inject(NotificationService);

  protected readonly isAgent = inject(AuthService).hasRole(Role.AGENT_MEDIATION);
  protected readonly reviews = new Loader<CompanyReview[]>([]);
  protected readonly filter = signal(TO_CHECK);

  protected readonly visible = computed(() =>
    this.reviews.data().filter((review) => matches(this.filter(), review.status)),
  );
  protected readonly options = computed(() =>
    withCounts(
      [
        [TO_CHECK, 'To check'],
        ['PUBLISHED', 'Published'],
        ['REJECTED', 'Rejected'],
        [ALL, 'All'],
      ],
      this.reviews.data(),
    ),
  );

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.reviews.load(this.api.allReviews());
  }

  protected publish(review: CompanyReview): void {
    // The backend has the same rule: without a confirmed hire, the note is required.
    const proofNeeded = review.status === 'PENDING' && review.workLink !== 'HIRE_CONFIRMED';
    this.forms
      .open({
        title: 'Publish this review?',
        message:
          'By publishing, you confirm that the author worked there. ' +
          (proofNeeded ? WORK_LINK_LABELS[review.workLink!] : ''),
        fields: [
          {
            key: 'note',
            label: proofNeeded ? 'How did you check it?' : 'Note (optional)',
            type: 'textarea',
            required: proofNeeded,
            maxLength: 1000,
            hint: 'Example: work contract checked',
          },
        ],
        confirmText: 'Checked, publish',
        submit: (v) =>
          this.api.moderateReview(review.id, {
            decision: 'APPROVE',
            authorVerified: true,
            note: v['note'] as string | undefined,
          }),
      })
      .subscribe(() => this.done('Review published'));
  }

  protected reject(review: CompanyReview): void {
    this.forms
      .open({
        title: 'Reject this review?',
        message: 'It will not be public. The author reads your note and can correct the review.',
        fields: [
          { key: 'note', label: 'Reason', type: 'textarea', required: true, maxLength: 1000 },
        ],
        confirmText: 'Reject',
        danger: true,
        submit: (v) =>
          this.api.moderateReview(review.id, {
            decision: 'REJECT',
            authorVerified: review.authorVerified,
            note: v['note'] as string,
          }),
      })
      .subscribe(() => this.done('Review rejected'));
  }

  private done(message: string): void {
    this.notify.success(message);
    this.load();
  }
}
