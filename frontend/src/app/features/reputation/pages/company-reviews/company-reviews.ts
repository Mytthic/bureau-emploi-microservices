import { Component, computed, effect, inject, input, untracked } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { FormControl } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { AuthService } from '@core/auth/auth.service';
import { Role } from '@core/auth/roles';
import { NotificationService } from '@shared/services/notification.service';
import { EmptyState, PageHeader } from '@shared/ui';
import { PublicReview } from '../../models/review.model';
import { Companies } from '../../services/companies';
import { Loader } from '../../services/loader';
import { MyIdentity } from '../../services/my-identity';
import { ReputationApi } from '../../services/reputation.api';
import { CompanyPicker, FormDialogService, LoadArea, ReviewCard, StarRating } from '../../ui';

/**
 * The public reviews of one company: /reputation/company-reviews?company=<id>.
 * A recruiter opens their own company by default, and can reply to its reviews or contest them.
 */
@Component({
  selector: 'app-company-reviews',
  imports: [
    DecimalPipe,
    RouterLink,
    MatButtonModule,
    MatIconModule,
    PageHeader,
    EmptyState,
    LoadArea,
    CompanyPicker,
    ReviewCard,
    StarRating,
  ],
  templateUrl: './company-reviews.html',
  styleUrl: '../../reputation.scss',
  styles: `
    .average {
      display: flex;
      align-items: center;
      gap: 12px;
      margin-bottom: 16px;
    }
    .average__value {
      font: var(--mat-sys-headline-medium);
    }
  `,
})
export class CompanyReviews {
  private readonly api = inject(ReputationApi);
  private readonly auth = inject(AuthService);
  private readonly identity = inject(MyIdentity);
  private readonly router = inject(Router);
  private readonly notify = inject(NotificationService);
  private readonly forms = inject(FormDialogService);

  protected readonly companies = inject(Companies);

  /** Filled by the router from the URL (?company=...). */
  readonly company = input<string>();

  protected readonly isCandidate = this.auth.hasRole(Role.CANDIDAT);
  private readonly isRecruiter = this.auth.hasRole(Role.RECRUTEUR);

  protected readonly companyId = computed(
    () => this.company() ?? (this.isRecruiter ? this.identity.companyId() : ''),
  );
  protected readonly isMyCompany = computed(
    () => this.isRecruiter && this.companyId() === this.identity.companyId(),
  );

  protected readonly picker = new FormControl('', { nonNullable: true });
  protected readonly reviews = new Loader<PublicReview[]>([]);
  protected readonly average = computed(() => {
    const list = this.reviews.data();
    return list.length ? list.reduce((sum, r) => sum + r.rating, 0) / list.length : 0;
  });

  constructor() {
    // Loads again each time the company in the URL changes.
    effect(() => {
      const id = this.companyId();
      untracked(() => {
        this.picker.setValue(id);
        this.load();
      });
    });
  }

  protected load(): void {
    if (this.companyId()) this.reviews.load(this.api.companyReviews(this.companyId()));
  }

  protected open(company: string): void {
    this.router.navigate([], { queryParams: { company } });
  }

  protected reply(review: PublicReview): void {
    this.forms
      .open({
        title: review.recruiterResponse ? 'Edit your reply' : 'Reply to this review',
        message: 'Your reply is public. Everybody sees it under the review.',
        fields: [
          {
            key: 'response',
            label: 'Reply',
            type: 'textarea',
            required: true,
            maxLength: 2000,
            value: review.recruiterResponse ?? '',
          },
        ],
        confirmText: 'Publish the reply',
        submit: (v) => this.api.replyToReview(review.id, v['response'] as string),
      })
      .subscribe(() => this.done('Reply published'));
  }

  protected dispute(review: PublicReview): void {
    this.forms
      .open({
        title: 'Contest this review',
        message:
          'A mediation agent will check it again. The review stays visible until the decision.',
        fields: [
          { key: 'reason', label: 'Reason', type: 'textarea', required: true, maxLength: 1000 },
        ],
        confirmText: 'Contest',
        submit: (v) => this.api.disputeReview(review.id, v['reason'] as string),
      })
      .subscribe(() => this.done('A mediation agent will check this review'));
  }

  private done(message: string): void {
    this.notify.success(message);
    this.load();
  }
}
