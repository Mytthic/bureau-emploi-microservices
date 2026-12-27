import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { MatTableModule } from '@angular/material/table';
import { MatButtonModule } from '@angular/material/button';
import { AuthService } from '@core/auth/auth.service';
import { Role } from '@core/auth/roles';
import { EmptyState, LoadingState, PageHeader, StatusBadge } from '@shared/ui';
import { ReputationApi } from '../../services/reputation.api';
import { CompanyReview } from '../../models/review.model';

/**
 * EXAMPLE PAGE (MS5), to copy for your own service. It shows the usual pattern:
 *   1. a feature service (ReputationApi) calls the gateway,
 *   2. the page keeps `loading` and the data in signals,
 *   3. the template uses the shared UI kit (page header, loading, empty state, badges)
 *      and an Angular Material table,
 *   4. the content depends on the user's role.
 */
@Component({
  selector: 'app-reputation-home',
  imports: [
    DatePipe,
    MatCardModule,
    MatIconModule,
    MatTableModule,
    MatButtonModule,
    PageHeader,
    EmptyState,
    LoadingState,
    StatusBadge,
  ],
  templateUrl: './reputation-home.html',
  styleUrl: './reputation-home.scss',
})
export class ReputationHome implements OnInit {
  private readonly reputationApi = inject(ReputationApi);
  protected readonly auth = inject(AuthService);

  protected readonly isCandidate = this.auth.hasRole(Role.CANDIDAT);
  protected readonly isModerator = this.auth.hasAnyRole([Role.AGENT_MEDIATION, Role.ADMIN]);

  protected readonly loading = signal(false);
  protected readonly failed = signal(false);
  protected readonly reviews = signal<CompanyReview[]>([]);

  protected readonly columns = ['company', 'rating', 'comment', 'status', 'createdAt'];

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    // A candidate sees their own reviews, an agent sees the ones waiting for moderation.
    const request = this.isCandidate
      ? this.reputationApi.myReviews()
      : this.isModerator
        ? this.reputationApi.reviewsByStatus('PENDING')
        : null;
    if (!request) return;

    this.loading.set(true);
    this.failed.set(false);
    request.subscribe({
      next: (reviews) => {
        this.reviews.set(reviews);
        this.loading.set(false);
      },
      // The error message is already shown by the HTTP error interceptor.
      error: () => {
        this.failed.set(true);
        this.loading.set(false);
      },
    });
  }

  /** 4 -> "★★★★☆" */
  stars(rating: number): string {
    const value = Math.max(0, Math.min(5, Math.round(rating)));
    return '★'.repeat(value) + '☆'.repeat(5 - value);
  }
}
