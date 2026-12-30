import { Component, OnInit, inject, signal } from '@angular/core';
import { FormControl } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatTabsModule } from '@angular/material/tabs';
import { AuthService } from '@core/auth/auth.service';
import { Role } from '@core/auth/roles';
import { NotificationService } from '@shared/services/notification.service';
import { EmptyState, PageHeader } from '@shared/ui';
import {
  Recommendation,
  RecommendationCreate,
  SignedRecommendation,
} from '../../models/recommendation.model';
import { Loader } from '../../services/loader';
import { ReputationApi } from '../../services/reputation.api';
import { CandidatePicker, FormDialogService, LoadArea, RecommendationCard } from '../../ui';

/**
 * CANDIDAT: the recommendations about me (I can contest an approved one) + the ones I wrote.
 * RECRUTEUR: the approved recommendations of a candidate + the ones I wrote.
 */
@Component({
  selector: 'app-recommendations',
  imports: [
    MatButtonModule,
    MatIconModule,
    MatTabsModule,
    PageHeader,
    EmptyState,
    LoadArea,
    CandidatePicker,
    RecommendationCard,
  ],
  templateUrl: './recommendations.html',
  styleUrl: '../../reputation.scss',
})
export class Recommendations implements OnInit {
  private readonly api = inject(ReputationApi);
  private readonly auth = inject(AuthService);
  private readonly forms = inject(FormDialogService);
  private readonly notify = inject(NotificationService);

  protected readonly isCandidate = this.auth.hasRole(Role.CANDIDAT);
  protected readonly isRecruiter = this.auth.hasRole(Role.RECRUTEUR);

  protected readonly aboutMe = new Loader<SignedRecommendation[]>([]);
  protected readonly written = new Loader<Recommendation[]>([]);
  protected readonly found = new Loader<SignedRecommendation[]>([]);

  protected readonly search = new FormControl('', { nonNullable: true });
  /** The candidate shown in the "Find a candidate" tab. */
  protected readonly candidateId = signal('');

  ngOnInit(): void {
    this.loadAboutMe();
    this.loadWritten();
  }

  protected loadAboutMe(): void {
    if (this.isCandidate) this.aboutMe.load(this.api.recommendationsAboutMe());
  }

  protected loadWritten(): void {
    this.written.load(this.api.recommendationsWritten());
  }

  protected show(candidateId: string): void {
    this.candidateId.set(candidateId);
    this.loadFound();
  }

  protected loadFound(): void {
    this.found.load(this.api.recommendationsOf(this.candidateId()));
  }

  protected write(): void {
    this.forms
      .open({
        title: 'Recommend a candidate',
        message:
          'A mediation agent checks it before recruiters can read it. Your name is shown with it.',
        fields: [
          {
            key: 'candidateId',
            label: 'Candidate',
            type: 'candidate',
            required: true,
            value: this.candidateId(),
          },
          {
            key: 'professionalRelationship',
            label: 'How do you know this person?',
            type: 'text',
            required: true,
            maxLength: 255,
            hint: 'Example: their manager at TechSolutions (2023-2025)',
          },
          {
            key: 'content',
            label: 'Recommendation',
            type: 'textarea',
            required: true,
            maxLength: 2000,
          },
        ],
        confirmText: 'Send',
        submit: (v) => this.api.createRecommendation(v as unknown as RecommendationCreate),
      })
      .subscribe(() => {
        this.notify.success('Recommendation sent. An agent will check it.');
        this.loadWritten();
      });
  }

  protected dispute(recommendation: SignedRecommendation): void {
    this.forms
      .open({
        title: 'Contest this recommendation',
        message:
          'It is hidden from recruiters until a mediation agent decides. You can contest it only once.',
        fields: [
          { key: 'reason', label: 'Reason', type: 'textarea', required: true, maxLength: 1000 },
        ],
        confirmText: 'Contest',
        submit: (v) => this.api.disputeRecommendation(recommendation.id, v['reason'] as string),
      })
      .subscribe(() => {
        this.notify.success('A mediation agent will check this recommendation');
        this.loadAboutMe();
      });
  }
}
