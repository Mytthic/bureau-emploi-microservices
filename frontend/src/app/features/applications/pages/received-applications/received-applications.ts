import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe, NgTemplateOutlet } from '@angular/common';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';
import { MatTableModule } from '@angular/material/table';
import { MatTabsModule } from '@angular/material/tabs';
import { EmptyState, LoadingState, PageHeader, StatusBadge } from '@shared/ui';
import { Application, candidateLabel } from '../../models/application.model';
import { ApplicationsApi } from '../../services/applications.api';
import { OfferTitles } from '../../services/offer-titles';
import { OfferTitle } from '../../components/offer-title/offer-title';

/**
 * RECRUTEUR: /applications/received
 * Every application sent to MY job offers, in two tabs:
 *   - Pending  : still to process (submitted, under review, shortlisted, interviewing)
 *   - Accepted : hired candidates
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
    LoadingState,
    StatusBadge,
    OfferTitle,
  ],
  templateUrl: './received-applications.html',
})
export class ReceivedApplications implements OnInit {
  private readonly api = inject(ApplicationsApi);
  private readonly titles = inject(OfferTitles);

  protected readonly loading = signal(false);
  protected readonly failed = signal(false);
  protected readonly applications = signal<Application[]>([]);

  protected readonly pending = computed(() => this.applications().filter((a) => a.status !== 'ACCEPTED'));
  protected readonly accepted = computed(() => this.applications().filter((a) => a.status === 'ACCEPTED'));

  protected readonly columns = ['candidate', 'jobOffer', 'status', 'appliedAt', 'actions'];
  protected readonly candidateLabel = candidateLabel;

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.failed.set(false);
    this.api.received().subscribe({
      next: (list) => {
        this.titles.load(list.map((a) => a.jobOfferId));
        this.applications.set(list);
        this.loading.set(false);
      },
      error: () => {
        this.failed.set(true);
        this.loading.set(false);
      },
    });
  }
}
