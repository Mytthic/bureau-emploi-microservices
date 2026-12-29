import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatChipsModule } from '@angular/material/chips';
import { MatIconModule } from '@angular/material/icon';
import { EmptyState, LoadingState, PageHeader, StatusBadge } from '@shared/ui';
import { CandidateProfileSummary } from '../../models/candidate.model';
import { CandidatesApi } from '../../services/candidates.api';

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
  ],
  templateUrl: './candidate-profile.html',
  styleUrl: './candidate-profile.scss',
})
export class CandidateProfileView implements OnInit {
  private readonly candidatesApi = inject(CandidatesApi);

  /** Route parameter `:id` bound via withComponentInputBinding(). */
  readonly id = input.required<string>();

  protected readonly loading = signal(false);
  protected readonly failed = signal(false);
  protected readonly profile = signal<CandidateProfileSummary | null>(null);

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.failed.set(false);
    this.candidatesApi.getCandidateProfile(this.id()).subscribe({
      next: (data) => {
        this.profile.set(data);
        this.loading.set(false);
      },
      error: () => {
        this.failed.set(true);
        this.loading.set(false);
      },
    });
  }
}
