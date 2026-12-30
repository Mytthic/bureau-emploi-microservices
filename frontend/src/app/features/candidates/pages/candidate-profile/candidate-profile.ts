import { DatePipe, Location } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatChipsModule } from '@angular/material/chips';
import { MatIconModule } from '@angular/material/icon';
import { RecommendationView } from '@features/reputation/models/recommendation.model';
import { Loader } from '@features/reputation/services/loader';
import { ReputationApi } from '@features/reputation/services/reputation.api';
import { LoadArea, RecommendationCard } from '@features/reputation/ui';
import { map } from 'rxjs';
import { EmptyState, LoadingState, PageHeader, StatusBadge } from '@shared/ui';
import {
  CONTRACT_TYPES,
  CandidateProfileSummary,
  ContractType,
  SKILL_LEVELS,
  SkillLevel,
} from '../../models/candidate.model';
import { CandidatesApi } from '../../services/candidates.api';
import { saveFile } from '../../services/save-file';

@Component({
  selector: 'app-candidate-profile',
  imports: [
    DatePipe,
    RouterLink,
    MatButtonModule,
    MatCardModule,
    MatChipsModule,
    MatIconModule,
    PageHeader,
    EmptyState,
    LoadingState,
    StatusBadge,
    LoadArea,
    RecommendationCard,
  ],
  templateUrl: './candidate-profile.html',
  styleUrl: './candidate-profile.scss',
})
export class CandidateProfileView implements OnInit {
  private readonly candidatesApi = inject(CandidatesApi);

  private readonly reputation = inject(ReputationApi);
  private readonly location = inject(Location);
  private readonly router = inject(Router);

  /** Route parameter `:id` bound via withComponentInputBinding(). None = the candidate looks at their own dossier. */
  readonly id = input<string>();
  protected readonly isPreview = computed(() => !this.id());

  protected readonly loading = signal(false);
  protected readonly failed = signal(false);
  protected readonly notFound = signal(false);
  protected readonly downloading = signal(false);
  protected readonly recommendations = new Loader<RecommendationView[]>([]);
  protected readonly profile = signal<CandidateProfileSummary | null>(null);

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.failed.set(false);
    const id = this.id();
    const request = id
      ? this.candidatesApi.getCandidateProfile(id)
      : this.candidatesApi.getMyProfileSummary();
    request.subscribe({
      next: (data) => {
        this.profile.set(data);
        this.loading.set(false);
        this.loadRecommendations();
      },
      error: (error: HttpErrorResponse) => {
        this.notFound.set(error.status === 404);
        this.failed.set(true);
        this.loading.set(false);
      },
    });
  }

  /** Asked to MS5 after the dossier: if it does not answer, the rest of the dossier is still here. */
  protected loadRecommendations(): void {
    const profile = this.profile();
    if (!profile) return;
    this.recommendations.load(
      this.isPreview()
        ? this.reputation
            .recommendationsAboutMe()
            .pipe(map((list) => list.filter((r) => r.status === 'APPROVED')))
        : this.reputation.recommendationsOf(profile.userId),
    );
  }

  /** The page before (an application, the directory...). Opened from a link, there is none. */
  protected back(): void {
    const { navigationId } = (this.location.getState() ?? {}) as { navigationId?: number };
    if ((navigationId ?? 0) > 1) this.location.back();
    else void this.router.navigate([this.isPreview() ? '/candidates' : '/candidates/directory']);
  }

  protected downloadCv(): void {
    const cv = this.profile()?.primaryCv;
    if (!cv || this.downloading()) return;
    const id = this.id();
    const request = id ? this.candidatesApi.downloadPrimaryCv(id) : this.candidatesApi.downloadCv(cv.id);

    this.downloading.set(true);
    request.subscribe({
      next: ({ body }) => {
        if (body) saveFile(body, cv.fileName);
        this.downloading.set(false);
      },
      error: () => this.downloading.set(false),
    });
  }

  protected levelLabel(level: SkillLevel): string {
    return SKILL_LEVELS.find((l) => l.value === level)?.label ?? level;
  }

  protected contractLabel(contract: ContractType): string {
    return CONTRACT_TYPES.find((c) => c.value === contract)?.label ?? contract;
  }
}
