import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { RouterLink } from '@angular/router';
import { EmptyState, LoadingState, PageHeader } from '@shared/ui';
import { Recommendation, Training } from '../../models/training.model';
import { AuthService } from '@core/auth/auth.service';
import { Role } from '@core/auth/roles';
import { TrainingsApi } from '../../services/trainings.api';

/** Public catalogue: published trainings, with a search box and a category filter. */
@Component({
  selector: 'app-training-home',
  imports: [
    RouterLink,
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatSelectModule,
    PageHeader,
    EmptyState,
    LoadingState,
  ],
  templateUrl: './training-home.html',
  styleUrl: './training-home.scss',
})
export class TrainingHome implements OnInit {
  private readonly api = inject(TrainingsApi);
  private readonly isCandidate = inject(AuthService).hasRole(Role.CANDIDAT);

  protected readonly loading = signal(true);
  protected readonly failed = signal(false);
  protected readonly trainings = signal<Training[]>([]);
  /** Candidate: at most 3 trainings that teach what the job offers ask. */
  protected readonly recommended = signal<Recommendation[]>([]);
  protected readonly search = signal('');
  protected readonly category = signal('');

  protected readonly categories = computed(() =>
    [...new Set(this.trainings().map((t) => t.category))].sort(),
  );

  /** Recalculated by Angular each time the list, the search or the category changes. */
  protected readonly visible = computed(() => {
    const text = this.search().trim().toLowerCase();
    return this.trainings().filter(
      (t) =>
        (!this.category() || t.category === this.category()) &&
        (!text || `${t.title} ${t.description}`.toLowerCase().includes(text)),
    );
  });

  ngOnInit(): void {
    this.load();
    if (this.isCandidate) {
      this.api.recommended().subscribe({
        next: (list) => this.recommended.set(list.slice(0, 3)),
        error: () => undefined, // e.g. job-service is stopped: the catalogue still works
      });
    }
  }

  load(): void {
    this.loading.set(true);
    this.failed.set(false);
    this.api.catalogue().subscribe({
      next: (trainings) => {
        this.trainings.set(trainings);
        this.loading.set(false);
      },
      error: () => {
        this.failed.set(true);
        this.loading.set(false);
      },
    });
  }

  clearFilters(): void {
    this.search.set('');
    this.category.set('');
  }
}
