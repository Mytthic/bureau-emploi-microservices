import { Component, OnInit, inject, input } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { NotificationService } from '@shared/services/notification.service';
import { EmptyState, PageHeader } from '@shared/ui';
import { CompanyReview, ReviewCreate } from '../../models/review.model';
import { Loader } from '../../services/loader';
import { ReputationApi } from '../../services/reputation.api';
import { FormDialogService, FormField, LoadArea, ReviewCard } from '../../ui';

/** CANDIDAT: the reviews I wrote, and the form to write a new one. */
@Component({
  selector: 'app-my-reviews',
  imports: [MatButtonModule, MatIconModule, PageHeader, EmptyState, LoadArea, ReviewCard],
  templateUrl: './my-reviews.html',
  styleUrl: '../../reputation.scss',
})
export class MyReviews implements OnInit {
  private readonly api = inject(ReputationApi);
  private readonly forms = inject(FormDialogService);
  private readonly notify = inject(NotificationService);

  /** From the URL (?reviewCompany=...): opens the form for this company. */
  readonly reviewCompany = input<string>();

  protected readonly reviews = new Loader<CompanyReview[]>([]);

  ngOnInit(): void {
    this.load();
    if (this.reviewCompany()) this.write();
  }

  protected load(): void {
    this.reviews.load(this.api.myReviews());
  }

  protected write(): void {
    this.forms
      .open({
        title: 'Write a review',
        message:
          'A mediation agent checks that you worked there before publishing. Your name is never shown.',
        fields: [
          {
            key: 'recruiterId',
            label: 'Company',
            type: 'company',
            required: true,
            value: this.reviewCompany() ?? '',
          },
          ...this.textFields(),
        ],
        confirmText: 'Send the review',
        submit: (v) => this.api.createReview(v as unknown as ReviewCreate),
      })
      .subscribe(() => {
        this.notify.success('Review sent. An agent will check it.');
        this.load();
      });
  }

  protected correct(review: CompanyReview): void {
    this.forms
      .open({
        title: review.status === 'REJECTED' ? 'Correct your review' : 'Edit your review',
        message: 'A mediation agent checks the new text before publishing it.',
        fields: this.textFields(review),
        confirmText: 'Send the review',
        submit: (v) =>
          this.api.updateReview(review.id, v as unknown as Omit<ReviewCreate, 'recruiterId'>),
      })
      .subscribe(() => {
        this.notify.success('Review sent. An agent will check it.');
        this.load();
      });
  }

  private textFields(review?: CompanyReview): FormField[] {
    return [
      { key: 'rating', label: 'Rating', type: 'rating', required: true, value: review?.rating },
      {
        key: 'comment',
        label: 'Your experience',
        type: 'textarea',
        required: true,
        maxLength: 2000,
        value: review?.comment,
      },
    ];
  }
}
