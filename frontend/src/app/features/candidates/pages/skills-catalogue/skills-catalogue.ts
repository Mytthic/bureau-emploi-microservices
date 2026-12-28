import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatTableModule } from '@angular/material/table';
import { AuthService } from '@core/auth/auth.service';
import { Role } from '@core/auth/roles';
import { NotificationService } from '@shared/services/notification.service';
import { EmptyState, LoadingState, PageHeader } from '@shared/ui';
import { SkillResponse } from '../../models/candidate.model';
import { CandidatesApi } from '../../services/candidates.api';

@Component({
  selector: 'app-skills-catalogue',
  imports: [
    FormsModule,
    ReactiveFormsModule,
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatTableModule,
    PageHeader,
    EmptyState,
    LoadingState,
  ],
  templateUrl: './skills-catalogue.html',
  styleUrl: './skills-catalogue.scss',
})
export class SkillsCatalogue implements OnInit {
  private readonly candidatesApi = inject(CandidatesApi);
  private readonly auth = inject(AuthService);
  private readonly notify = inject(NotificationService);
  private readonly fb = inject(FormBuilder);

  protected readonly isAdmin = computed(() => this.auth.hasRole(Role.ADMIN));
  protected readonly loading = signal(false);
  protected readonly saving = signal(false);
  protected readonly failed = signal(false);
  protected readonly skills = signal<SkillResponse[]>([]);
  protected readonly search = signal('');

  protected readonly columns = ['name', 'category'];

  protected readonly form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(100)]],
    category: ['', [Validators.maxLength(100)]],
  });

  protected readonly filteredSkills = computed(() => {
    const q = this.search().trim().toLowerCase();
    if (!q) return this.skills();
    return this.skills().filter((s) =>
      `${s.name} ${s.category ?? ''}`.toLowerCase().includes(q),
    );
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.failed.set(false);
    this.candidatesApi.listSkillCatalogue().subscribe({
      next: (list) => {
        this.skills.set(list);
        this.loading.set(false);
      },
      error: () => {
        this.failed.set(true);
        this.loading.set(false);
      },
    });
  }

  createSkill(): void {
    if (this.form.invalid || this.saving()) return;
    const raw = this.form.getRawValue();
    this.saving.set(true);
    this.candidatesApi
      .createSkill({
        name: raw.name.trim(),
        category: raw.category.trim() || null,
      })
      .subscribe({
        next: (created) => {
          this.skills.update((prev) =>
            [...prev, created].sort((a, b) => a.name.localeCompare(b.name)),
          );
          this.form.reset();
          this.saving.set(false);
          this.notify.success(`Skill "${created.name}" added to catalogue`);
        },
        error: () => {
          this.saving.set(false);
        },
      });
  }
}
