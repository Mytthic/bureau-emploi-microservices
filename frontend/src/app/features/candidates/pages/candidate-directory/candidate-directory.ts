import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { MatAutocompleteModule } from '@angular/material/autocomplete';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatChip, MatChipSet } from '@angular/material/chips';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatTableModule } from '@angular/material/table';
import { EmptyState, LoadingState, PageHeader, StatusBadge } from '@shared/ui';
import { CandidateListItem, EDUCATION_LEVELS, ProfileStatus } from '../../models/candidate.model';
import { CandidatesApi } from '../../services/candidates.api';

@Component({
  selector: 'app-candidate-directory',
  imports: [
    FormsModule,
    RouterLink,
    MatAutocompleteModule,
    MatButtonModule,
    MatCardModule,
    MatChip,
    MatChipSet,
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
  protected readonly candidates = signal<CandidateListItem[]>([]);
  protected readonly query = signal('');
  protected readonly statusFilter = signal<'ALL' | ProfileStatus>('ALL');

  protected readonly skill = signal('');
  protected readonly educationFilter = signal('ALL');
  protected readonly educationLevels = EDUCATION_LEVELS;

  protected readonly columns = ['name', 'city', 'educationLevel', 'skills', 'status', 'actions'];

  private readonly allSkills = computed(() =>
    [...new Set(this.candidates().flatMap((c) => c.skills))].sort((a, b) => a.localeCompare(b)),
  );
  protected readonly suggestedSkills = computed(() => {
    const typed = this.skill().trim().toLowerCase();
    return this.allSkills().filter((s) => s.toLowerCase().includes(typed));
  });

  protected readonly filteredCandidates = computed(() => {
    const q = this.query().trim().toLowerCase();
    const status = this.statusFilter();
    const education = this.educationFilter();
    const hasSkill = this.skillFilter();
    return this.candidates().filter((c) => {
      if (status !== 'ALL' && c.status !== status) return false;
      if (education !== 'ALL' && c.educationLevel !== education) return false;
      if (!c.skills.some(hasSkill) && this.skill().trim()) return false;
      if (!q) return true;
      const haystack = `${c.firstName} ${c.lastName} ${c.city ?? ''} ${c.educationLevel ?? ''}`.toLowerCase();
      return haystack.includes(q);
    });
  });

  /** "Java" finds Java and not JavaScript; "jav", which is no skill, finds both. */
  private skillFilter(): (skill: string) => boolean {
    const typed = this.skill().trim().toLowerCase();
    const exact = this.allSkills().some((s) => s.toLowerCase() === typed);
    return (s) => (exact ? s.toLowerCase() === typed : s.toLowerCase().includes(typed));
  }

  protected clearFilters(): void {
    this.query.set('');
    this.skill.set('');
    this.educationFilter.set('ALL');
    this.statusFilter.set('ALL');
  }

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
