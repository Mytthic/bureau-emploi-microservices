import { DatePipe, NgTemplateOutlet } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { MatTabsModule } from '@angular/material/tabs';
import { Observable, catchError, of, throwError } from 'rxjs';
import { ApplicationsApi } from '@features/applications/services/applications.api';
import { Loader } from '@features/reputation/services/loader';
import { LoadArea } from '@features/reputation/ui';
import { ConfirmService } from '@shared/services/confirm.service';
import { NotificationService } from '@shared/services/notification.service';
import { EmptyState, PageHeader, StatusBadge } from '@shared/ui';
import { OfferFacts } from '../../components/offer-facts/offer-facts';
import { JobOffer, JobOfferHistory, Recruiter, isClosedOffer } from '../../models/job.model';
import { JobsApi } from '../../services/jobs.api';

/** /jobs/mine, RECRUTEUR: my company, my offers and what to do with each one. */
@Component({
  selector: 'app-my-jobs',
  imports: [
    DatePipe,
    NgTemplateOutlet,
    RouterLink,
    MatButtonModule,
    MatCardModule,
    MatIconModule,
    MatTabsModule,
    OfferFacts,
    PageHeader,
    EmptyState,
    LoadArea,
    StatusBadge,
  ],
  templateUrl: './my-jobs.html',
  styleUrl: './my-jobs.scss',
})
export class MyJobs implements OnInit {
  private readonly api = inject(JobsApi);
  private readonly applications = inject(ApplicationsApi);
  private readonly notify = inject(NotificationService);
  private readonly confirm = inject(ConfirmService);

  /** null = the recruiter has not filled in the company yet. */
  protected readonly company = new Loader<Recruiter | null>(null);
  protected readonly offers = new Loader<JobOffer[]>([]);
  protected readonly active = computed(() => this.offers.data().filter((o) => !isClosedOffer(o)));
  protected readonly closed = computed(() => this.offers.data().filter(isClosedOffer));
  /** Number of applications of each offer. null = application-service does not answer. */
  protected readonly counts = signal<Record<string, number> | null>(null);
  protected readonly history = signal<{ offerId: string; entries: JobOfferHistory[] } | null>(null);

  protected readonly verified = computed(() => this.company.data()?.verificationStatus === 'VERIFIED');

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    const company = this.api
      .myRecruiterProfile()
      .pipe(catchError((error: HttpErrorResponse) => (error.status === 404 ? of(null) : throwError(() => error))));
    this.company.load(company, (found) => {
      if (found) this.loadOffers();
    });
  }

  private loadOffers(): void {
    this.history.set(null);
    this.offers.load(this.api.mine());
    this.applications.received().subscribe({
      next: (list) => {
        const counts: Record<string, number> = {};
        for (const a of list) counts[a.jobOfferId] = (counts[a.jobOfferId] ?? 0) + 1;
        this.counts.set(counts);
      },
      error: () => this.counts.set(null),
    });
  }

  protected submit(offer: JobOffer): void {
    this.run(this.api.submitOffer(offer.id), 'Sent to the administrator');
  }

  protected publish(offer: JobOffer): void {
    this.run(this.api.publishOffer(offer.id), 'Offer published');
  }

  protected close(offer: JobOffer): void {
    this.ask(
      `Close "${offer.title}"?`,
      'Candidates cannot see it or apply any more. A closed offer cannot be opened again.',
      'Close the offer',
      () => this.run(this.api.closeOffer(offer.id), 'Offer closed'),
    );
  }

  protected delete(offer: JobOffer): void {
    this.ask(`Delete "${offer.title}"?`, 'This cannot be undone.', 'Delete', () =>
      this.run(this.api.deleteOffer(offer.id), 'Offer deleted'),
    );
  }

  protected toggleHistory(offer: JobOffer): void {
    if (this.history()?.offerId === offer.id) {
      this.history.set(null);
      return;
    }
    this.api.history(offer.id).subscribe((entries) => this.history.set({ offerId: offer.id, entries }));
  }

  private ask(title: string, message: string, confirmText: string, action: () => void): void {
    this.confirm.ask({ title, message, confirmText, danger: true }).subscribe((yes) => {
      if (yes) action();
    });
  }

  private run(request: Observable<unknown>, message: string): void {
    request.subscribe(() => {
      this.notify.success(message);
      this.loadOffers();
    });
  }
}
