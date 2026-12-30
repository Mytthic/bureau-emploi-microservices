import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { AuthService } from '@core/auth/auth.service';
import { Role } from '@core/auth/roles';
import { NotificationService } from '@shared/services/notification.service';
import { EmptyState, PageHeader } from '@shared/ui';
import { Recommendation } from '../../models/recommendation.model';
import { ALL, TO_CHECK, matches, withCounts } from '../../services/filters';
import { Loader } from '../../services/loader';
import { ReputationApi } from '../../services/reputation.api';
import { FormDialogService, LoadArea, RecommendationCard, StatusFilter } from '../../ui';

/** AGENT_MEDIATION: approve or reject the recommendations. ADMIN: read only. */
@Component({
  selector: 'app-recommendation-moderation',
  imports: [MatButtonModule, PageHeader, EmptyState, LoadArea, RecommendationCard, StatusFilter],
  template: `
    <app-page-header
      title="Check the recommendations"
      subtitle="Recruiters only read the ones you approve"
      icon="recommend"
    />
    <app-load-area [loader]="recommendations" (retry)="load()" />
    @if (recommendations.ready()) {
      <app-status-filter [options]="options()" [(value)]="filter" />
      <div class="stack">
        @for (item of visible(); track item.id) {
          <app-recommendation-card [recommendation]="item">
            @if (isAgent && (item.status === 'PENDING' || item.status === 'DISPUTED')) {
              <button matButton (click)="reject(item)">Reject</button>
              <button matButton="filled" (click)="approve(item)">
                {{ item.status === 'DISPUTED' ? 'Keep it approved' : 'Approve' }}
              </button>
            }
          </app-recommendation-card>
        } @empty {
          <app-empty-state
            icon="task_alt"
            title="Nothing here"
            message="No recommendation to show."
          />
        }
      </div>
    }
  `,
  styleUrl: '../../reputation.scss',
})
export class RecommendationModerationPage implements OnInit {
  private readonly api = inject(ReputationApi);
  private readonly forms = inject(FormDialogService);
  private readonly notify = inject(NotificationService);

  protected readonly isAgent = inject(AuthService).hasRole(Role.AGENT_MEDIATION);
  protected readonly recommendations = new Loader<Recommendation[]>([]);
  protected readonly filter = signal(TO_CHECK);

  protected readonly visible = computed(() =>
    this.recommendations.data().filter((item) => matches(this.filter(), item.status)),
  );
  protected readonly options = computed(() =>
    withCounts(
      [
        [TO_CHECK, 'To check'],
        ['APPROVED', 'Approved'],
        ['REJECTED', 'Rejected'],
        [ALL, 'All'],
      ],
      this.recommendations.data(),
    ),
  );

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.recommendations.load(this.api.allRecommendations());
  }

  protected approve(item: Recommendation): void {
    this.forms
      .open({
        title: 'Approve this recommendation?',
        message: 'Recruiters will be able to read it.',
        fields: [{ key: 'note', label: 'Note (optional)', type: 'textarea', maxLength: 1000 }],
        confirmText: 'Approve',
        submit: (v) =>
          this.api.moderateRecommendation(item.id, 'APPROVE', v['note'] as string | undefined),
      })
      .subscribe(() => this.done('Recommendation approved'));
  }

  protected reject(item: Recommendation): void {
    this.forms
      .open({
        title: 'Reject this recommendation?',
        message: 'This decision is final. The author reads your note and can write a new one.',
        fields: [
          { key: 'note', label: 'Reason', type: 'textarea', required: true, maxLength: 1000 },
        ],
        confirmText: 'Reject',
        danger: true,
        submit: (v) => this.api.moderateRecommendation(item.id, 'REJECT', v['note'] as string),
      })
      .subscribe(() => this.done('Recommendation rejected'));
  }

  private done(message: string): void {
    this.notify.success(message);
    this.load();
  }
}
