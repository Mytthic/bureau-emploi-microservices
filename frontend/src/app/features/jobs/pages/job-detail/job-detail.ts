import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { AuthService } from '@core/auth/auth.service';
import { Role } from '@core/auth/roles';
import { ApplyButton } from '@features/applications/components/apply-button/apply-button';
import { Apply } from '@features/applications/services/apply';
import { CompanyRatingLink } from '@features/reputation/ui';
import { EmptyState, LoadingState, PageHeader } from '@shared/ui';
import { OfferFacts } from '../../components/offer-facts/offer-facts';
import { JobMatch, JobOffer, publishedText } from '../../models/job.model';
import { JobsApi } from '../../services/jobs.api';

/** /jobs/:id, public: everything about one open offer. */
@Component({
  selector: 'app-job-detail',
  imports: [
    RouterLink,
    MatButtonModule,
    MatCardModule,
    MatIconModule,
    ApplyButton,
    CompanyRatingLink,
    OfferFacts,
    PageHeader,
    EmptyState,
    LoadingState,
  ],
  templateUrl: './job-detail.html',
  styles: `
    h2 {
      margin: 24px 0 8px;
      font: var(--mat-sys-title-medium);
    }
    .description {
      margin: 0 0 24px;
      white-space: pre-line;
      overflow-wrap: anywhere;
    }
  `,
})
export class JobDetail implements OnInit {
  private readonly api = inject(JobsApi);
  private readonly apply = inject(Apply);
  private readonly isCandidate = inject(AuthService).hasRole(Role.CANDIDAT);

  /** Route parameter ":id" (withComponentInputBinding). */
  readonly id = input.required<string>();

  protected readonly publishedText = publishedText;
  protected readonly offer = signal<JobOffer | null>(null);
  protected readonly match = signal<JobMatch | undefined>(undefined);
  protected readonly loading = signal(true);
  protected readonly closed = signal(false);

  ngOnInit(): void {
    this.load();
    if (!this.isCandidate) return;
    this.apply.load();
    this.api.matches().subscribe((list) => this.match.set(list.find((m) => m.jobId === this.id())));
  }

  protected load(): void {
    this.loading.set(true);
    this.api.one(this.id()).subscribe({
      next: (offer) => {
        this.offer.set(offer);
        this.loading.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.closed.set(error.status === 404 || error.status === 400); // 400 = a wrong address
        this.loading.set(false);
      },
    });
  }
}
