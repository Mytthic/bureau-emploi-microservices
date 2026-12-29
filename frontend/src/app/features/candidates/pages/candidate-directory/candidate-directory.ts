import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatTableModule } from '@angular/material/table';
import { EmptyState, LoadingState, PageHeader, StatusBadge } from '@shared/ui';
import { CandidateSummary, ProfileStatus } from '../../models/candidate.model';
import { CandidatesApi } from '../../services/candidates.api';

@Component({
  selector: 'app-candidate-directory',
  imports: [
    FormsModule,
    RouterLink,
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatSelectModule,
    MatTableModule,
    PageHeader,
    EmptyState,
    LoadingState,
    StatusBadge,
  ],
  templateUrl: './candidate-directory.html',
  styleUrl: './candidate-directory.scss',
})
export class CandidateDirectory implements OnInit {
  private readonly candidatesApi = inject(CandidatesApi);

  protected readonly loading = signal(false);
  protected readonly failed = signal(false);
  protected readonly candidates = signal<CandidateSummary[]>([]);
  protected readonly query = signal('');
  protected readonly statusFilter = signal<'ALL' | ProfileStatus>('ALL');

  protected readonly columns = ['name', 'city', 'educationLevel', 'status', 'actions'];

  protected readonly filteredCandidates = computed(() => {
    const q = this.query().trim().toLowerCase();
    const status = this.statusFilter();
    return this.candidates().filter((c) => {
      if (status !== 'ALL' && c.status !== status) return false;
      if (!q) return true;
      const haystack = `${c.firstName} ${c.lastName} ${c.city ?? ''} ${c.educationLevel ?? ''}`.toLowerCase();
      return haystack.includes(q);
    });
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.failed.set(false);
    this.candidatesApi.listCandidates().subscribe({
      next: (list) => {
        this.candidates.set(list);
        this.loading.set(false);
      },
      error: () => {
        this.failed.set(true);
        this.loading.set(false);
      },
    });
  }
}
