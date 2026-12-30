import { Component, OnInit, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { MatTabsModule } from '@angular/material/tabs';
import { Observable } from 'rxjs';
import { Loader } from '@features/reputation/services/loader';
import { FormDialogService, LoadArea } from '@features/reputation/ui';
import { NotificationService } from '@shared/services/notification.service';
import { EmptyState, PageHeader } from '@shared/ui';
import { OfferFacts } from '../../components/offer-facts/offer-facts';
import { JobCategory, JobOffer, Recruiter } from '../../models/job.model';
import { JobsApi } from '../../services/jobs.api';

/** /jobs/review, ADMIN: the offers and the companies that wait for a decision, and the categories. */
@Component({
  selector: 'app-job-review',
  imports: [
    MatButtonModule,
    MatCardModule,
    MatIconModule,
    MatTabsModule,
    OfferFacts,
    PageHeader,
    EmptyState,
    LoadArea,
  ],
  templateUrl: './job-review.html',
  styleUrl: './job-review.scss',
})
export class JobReview implements OnInit {
  private readonly api = inject(JobsApi);
  private readonly forms = inject(FormDialogService);
  private readonly notify = inject(NotificationService);

  protected readonly offers = new Loader<JobOffer[]>([]);
  protected readonly companies = new Loader<Recruiter[]>([]);
  protected readonly categories = new Loader<JobCategory[]>([]);

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.offers.load(this.api.pendingOffers());
    this.companies.load(this.api.pendingRecruiters());
    this.categories.load(this.api.categories());
  }

  protected approve(offer: JobOffer): void {
    this.api.approveOffer(offer.id).subscribe(() => this.done('Offer approved: the recruiter can publish it'));
  }

  protected reject(offer: JobOffer): void {
    this.askReason(`Refuse "${offer.title}"?`, 'Offer refused', (reason) => this.api.rejectOffer(offer.id, reason));
  }

  protected verifyCompany(company: Recruiter): void {
    this.api.verifyRecruiter(company.id).subscribe(() => this.done(`${company.companyName} is verified`));
  }

  protected rejectCompany(company: Recruiter): void {
    this.askReason(`Refuse ${company.companyName}?`, 'Company refused', (reason) =>
      this.api.rejectRecruiter(company.id, reason),
    );
  }

  protected addCategory(): void {
    this.forms
      .open({
        title: 'New category',
        fields: [
          { key: 'name', label: 'Name', type: 'text', required: true, maxLength: 100 },
          { key: 'description', label: 'Description (optional)', type: 'text', maxLength: 250 },
        ],
        confirmText: 'Add',
        submit: (value) =>
          this.api.createCategory({
            name: String(value['name']),
            description: String(value['description'] ?? ''),
          }),
      })
      .subscribe(() => this.done('Category added'));
  }

  private askReason(title: string, message: string, send: (reason: string) => Observable<unknown>): void {
    this.forms
      .open({
        title,
        message: 'Tell the recruiter what to correct. They can then send it again.',
        fields: [{ key: 'reason', label: 'Reason', type: 'textarea', required: true, maxLength: 250 }],
        confirmText: 'Refuse',
        danger: true,
        submit: (value) => send(String(value['reason'])),
      })
      .subscribe(() => this.done(message));
  }

  private done(message: string): void {
    this.notify.success(message);
    this.load();
  }
}
