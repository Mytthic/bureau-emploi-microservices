import { Component, OnInit, computed, inject, input } from '@angular/core';
import { DatePipe, NgTemplateOutlet } from '@angular/common';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { MatTableModule } from '@angular/material/table';
import { MatTabsModule } from '@angular/material/tabs';
import { Loader } from '@features/reputation/services/loader';
import { LoadArea } from '@features/reputation/ui';
import { EmptyState, PageHeader, StatusBadge } from '@shared/ui';
import { Application, candidateLabel, isFinal } from '../../models/application.model';
import { ApplicationsApi } from '../../services/applications.api';
import { OfferTitles } from '../../services/offer-titles';
import { OfferTitle } from '../../components/offer-title/offer-title';

/**
 * RECRUTEUR: /applications/received
 * Every application sent to MY job offers, in three tabs:
 *   - Pending  : still to process (submitted, under review, shortlisted, interviewing)
 *   - Accepted : hired candidates
 *   - Closed   : refused by me, or withdrawn by the candidate
 * Applications with an ADMIN warning are not shown (the backend hides them).
 */
@Component({
  selector: 'app-received-applications',
  imports: [
    DatePipe,
    NgTemplateOutlet,
    RouterLink,
    MatButtonModule,
    MatCardModule,
    MatIconModule,
    MatTableModule,
    MatTabsModule,
    PageHeader,
    EmptyState,
    LoadArea,
    StatusBadge,
    OfferTitle,
  ],
  templateUrl: './received-applications.html',
})
export class ReceivedApplications implements OnInit {
  private readonly api = inject(ApplicationsApi);
  private readonly titles = inject(OfferTitles);

  protected readonly applications = new Loader<Application[]>([]);

  /** From the URL (?offer=...): only the applications to this offer. */
  readonly offer = input<string>();
  private readonly shown = computed(() => {
    const offer = this.offer();
    const all = this.applications.data();
    return offer ? all.filter((a) => a.jobOfferId === offer) : all;
  });

  protected readonly offerTitle = computed(() => this.titles.of(this.offer() ?? '')?.title ?? 'one offer');

  protected readonly pending = computed(() => this.shown().filter((a) => !isFinal(a.status)));
  protected readonly accepted = computed(() => this.shown().filter((a) => a.status === 'ACCEPTED'));
  protected readonly closed = computed(() =>
    this.shown().filter((a) => a.status === 'REJECTED' || a.status === 'WITHDRAWN'),
  );

  protected readonly columns = ['candidate', 'jobOffer', 'status', 'appliedAt', 'actions'];
  protected readonly candidateLabel = candidateLabel;

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.applications.load(this.api.received(), (list) => this.titles.load(list.map((a) => a.jobOfferId)));
  }
}
