import { Component, computed, effect, inject, input, untracked } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { Observable, map } from 'rxjs';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { AuthService } from '@core/auth/auth.service';
import { Role } from '@core/auth/roles';
import { NotificationService } from '@shared/services/notification.service';
import { EmptyState, PageHeader } from '@shared/ui';
import { VisibleReview } from '../../models/review.model';
import { Companies } from '../../services/companies';
import { Loader } from '../../services/loader';
import { MyIdentity } from '../../services/my-identity';
import { ReputationApi } from '../../services/reputation.api';
import { FormDialogService, LoadArea, ReviewCard, StarRating } from '../../ui';
import { CompanyList } from './company-list';

/**
 * All the companies with their rating, or the reviews of one company (?company=<id>).
 * A recruiter opens their own company by default (?company=all shows the list), and can reply to
 * its reviews or contest them.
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
    CompanyList,
    ReviewCard,
    StarRating,
  ],
  templateUrl: './company-reviews.html',
  styleUrl: '../../reputation.scss',
  styles: `
    .privacy {
      display: flex;
      align-items: center;
      gap: 8px;
      margin: 0 0 16px;
      padding: 8px 12px;
      border-radius: 8px;
      background: var(--mat-sys-surface-container-low);
      color: var(--mat-sys-on-surface-variant);
      font: var(--mat-sys-body-medium);
    }
    .privacy mat-icon {
      flex: none;
      width: 20px;
      height: 20px;
      font-size: 20px;
      color: var(--mat-sys-primary);
    }
    .back {
      margin-bottom: 12px;
    }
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
  private readonly notify = inject(NotificationService);
  private readonly forms = inject(FormDialogService);

  protected readonly companies = inject(Companies);

  /** Filled by the router from the URL (?company=...). */
  readonly company = input<string>();

  protected readonly isCandidate = this.auth.hasRole(Role.CANDIDAT);
  protected readonly isStaff =
    this.auth.hasRole(Role.AGENT_MEDIATION) || this.auth.hasRole(Role.ADMIN);
  private readonly isRecruiter = this.auth.hasRole(Role.RECRUTEUR);

  /** Empty: show the list of the companies. */
  protected readonly companyId = computed(() => {
    const company = this.company() ?? (this.isRecruiter ? this.identity.companyId() : '');
    return company === 'all' ? '' : company;
  });
  protected readonly isMyCompany = computed(
    () => this.isRecruiter && !!this.companyId() && this.companyId() === this.identity.companyId(),
  );

  protected readonly reviews = new Loader<VisibleReview[]>([]);
  protected readonly average = computed(() => {
    const list = this.reviews.data();
    return list.length ? list.reduce((sum, r) => sum + r.rating, 0) / list.length : 0;
  });

  constructor() {
    this.companies.load();
    // Loads again each time the company in the URL changes.
    effect(() => {
      this.companyId();
      untracked(() => this.load());
    });
  }

  protected load(): void {
    const id = this.companyId();
    if (!id) return;
    this.reviews.load(this.isStaff ? this.withNames(id) : this.api.companyReviews(id));
  }

  /** The agents and the admin may read the full reviews: the same list, with the authors. */
  private withNames(id: string): Observable<VisibleReview[]> {
    const visible = ['PUBLISHED', 'DISPUTED'];
    return this.api
      .allReviews()
      .pipe(
        map((all) =>
          all
            .filter((r) => r.recruiterId === id && visible.includes(r.status))
            .map((r) => ({ ...r, keptAfterDispute: false })),
        ),
      );
  }

  protected reply(review: VisibleReview): void {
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

  protected dispute(review: VisibleReview): void {
    this.forms
      .open({
        title: 'Contest this review',
        message:
          'A mediation agent will check it again. The review stays visible until the decision. You can contest it only once.',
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
