import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatTabsModule } from '@angular/material/tabs';
import { AuthService } from '@core/auth/auth.service';
import { Role } from '@core/auth/roles';
import { NotificationService } from '@shared/services/notification.service';
import { EmptyState, PageHeader } from '@shared/ui';
import {
  Recommendation,
  RecommendationCreate,
  RecommendationView,
} from '../../models/recommendation.model';
import { Loader } from '../../services/loader';
import { ReputationApi } from '../../services/reputation.api';
import { FormDialogService, LoadArea, RecommendationCard, isReference } from '../../ui';

/**
 * CANDIDAT: the recommendations about me (I can contest an approved one) + the ones I wrote.
 * RECRUTEUR: the approved recommendations of a candidate + the ones I wrote.
 */
@Component({
  selector: 'app-recommendations',
  imports: [
    FormsModule,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatTabsModule,
    PageHeader,
    EmptyState,
    LoadArea,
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

  protected readonly aboutMe = new Loader<RecommendationView[]>([]);
  protected readonly written = new Loader<Recommendation[]>([]);
  protected readonly found = new Loader<RecommendationView[]>([]);

  protected search = '';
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

  protected find(): void {
    const id = this.search.trim();
    if (!isReference(id)) {
      this.notify.error('Paste the full reference of the candidate (36 characters).');
      return;
    }
    this.candidateId.set(id);
    this.loadFound();
  }

  protected loadFound(): void {
    this.found.load(this.api.recommendationsOf(this.candidateId()));
  }

  protected write(): void {
    this.forms
      .open({
        title: 'Recommend a candidate',
        message: 'A mediation agent checks it before recruiters can read it.',
        fields: [
          {
            key: 'candidateId',
            label: 'Candidate reference',
            type: 'reference',
            required: true,
            hint: 'The candidate gives you this reference',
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

  protected dispute(recommendation: RecommendationView): void {
    this.forms
      .open({
        title: 'Contest this recommendation',
        message: 'It is hidden from recruiters until a mediation agent decides.',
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
