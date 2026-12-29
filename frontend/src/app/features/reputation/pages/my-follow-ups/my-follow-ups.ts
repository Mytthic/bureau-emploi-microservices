import { Component, OnInit, inject } from '@angular/core';
import { DatePipe } from '@angular/common';
import { Router } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { EmptyState, PageHeader, StatusBadge } from '@shared/ui';
import { FollowUp } from '../../models/follow-up.model';
import { ComplaintRequestForm } from '../../services/complaint-request-form';
import { Loader } from '../../services/loader';
import { ReputationApi } from '../../services/reputation.api';
import { LoadArea, Reference } from '../../ui';

/** CANDIDAT: my follow-ups after being hired. From an active one I can ask for help. */
@Component({
  selector: 'app-my-follow-ups',
  imports: [
    DatePipe,
    MatButtonModule,
    MatCardModule,
    PageHeader,
    EmptyState,
    StatusBadge,
    LoadArea,
    Reference,
  ],
  template: `
    <app-page-header
      title="My follow-ups"
      subtitle="The support you get after being hired"
      icon="work_history"
    />
    <app-load-area [loader]="followUps" (retry)="load()" />
    @if (followUps.ready()) {
      <div class="stack">
        @for (item of followUps.data(); track item.id) {
          <mat-card appearance="outlined">
            <mat-card-content>
              <div class="item-head">
                <h2 class="item-title">
                  Job at company <app-reference [value]="item.recruiterId" />
                </h2>
                <app-status-badge class="push-right" [status]="item.status" />
              </div>
              <div class="meta">
                <span>Opened on {{ item.createdAt | date: 'mediumDate' }}</span>
                @if (item.hireConfirmedAt) {
                  <span>Hire confirmed on {{ item.hireConfirmedAt | date: 'mediumDate' }}</span>
                }
              </div>
              @if (item.status === 'PENDING_CONFIRMATION') {
                <p class="user-text">An agent will check that you have really started this job.</p>
              }
              @if (item.status === 'ACTIVE') {
                <div class="item-actions">
                  <button matButton="tonal" (click)="askForHelp(item)">Report a problem</button>
                </div>
              }
            </mat-card-content>
          </mat-card>
        } @empty {
          <app-empty-state
            icon="work_history"
            title="No follow-ups yet"
            message="A follow-up opens when a company accepts your application."
          />
        }
      </div>
    }
  `,
  styleUrl: '../../reputation.scss',
})
export class MyFollowUps implements OnInit {
  private readonly api = inject(ReputationApi);
  private readonly form = inject(ComplaintRequestForm);
  private readonly router = inject(Router);

  protected readonly followUps = new Loader<FollowUp[]>([]);

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.followUps.load(this.api.myFollowUps());
  }

  protected askForHelp(followUp: FollowUp): void {
    this.form
      .open(followUp)
      .subscribe(() => this.router.navigateByUrl('/reputation/my-complaint-requests'));
  }
}
