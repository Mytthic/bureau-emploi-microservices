import { Component, ElementRef, computed, inject, signal, viewChild } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatAutocompleteModule } from '@angular/material/autocomplete';
import { MatButtonModule } from '@angular/material/button';
import { MatChipsModule } from '@angular/material/chips';
import { MAT_DIALOG_DATA, MatDialogModule } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { catchError, of, switchMap, tap } from 'rxjs';
import { DialogSave } from '@features/applications/components/dialog-save';
import { CandidatesApi } from '@features/candidates/services/candidates.api';
import { Training, TrainingRequest } from '../models/training.model';
import { TrainingsApi } from '../services/trainings.api';

/** Create (data = null) or edit a training. Closes with the saved Training. */
@Component({
  selector: 'app-training-dialog',
  imports: [
    ReactiveFormsModule,
    MatAutocompleteModule,
    MatButtonModule,
    MatChipsModule,
    MatDialogModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
  ],
  template: `
    <h2 mat-dialog-title>{{ data ? 'Edit the training' : 'New training' }}</h2>
    <form [formGroup]="form" (ngSubmit)="submit(isDraft)">
      <mat-dialog-content
        ><div class="form-grid">
          @if (data?.status === 'PUBLISHED') {
            <p class="hint full-width">
              After your changes, this training leaves the catalogue until the admin approves the new
              version. Then it comes back alone. The enrolled candidates keep their seats.
            </p>
          } @else if (data?.status === 'APPROVED') {
            <p class="hint full-width">
              This training is already approved. After your changes, the admin must approve it
              again.
            </p>
          } @else if (data?.rejectionReason) {
            <p class="full-width"><strong>The admin refused it:</strong> {{ data?.rejectionReason }}</p>
          }
          <mat-form-field class="full-width">
            <mat-label>Title</mat-label>
            <input matInput formControlName="title" maxlength="150" />
            <mat-error>The title is required</mat-error>
          </mat-form-field>
          <mat-form-field>
            <mat-label>Category</mat-label>
            <input
              matInput
              formControlName="category"
              maxlength="100"
              placeholder="Choose or type"
              [matAutocomplete]="categoryList"
            />
            <mat-autocomplete #categoryList="matAutocomplete">
              @for (name of shownCategories(); track name) {
                <mat-option [value]="name">{{ name }}</mat-option>
              }
            </mat-autocomplete>
            <mat-error>The category is required</mat-error>
          </mat-form-field>
          <mat-form-field>
            <mat-label>Duration (hours)</mat-label>
            <input matInput type="number" min="1" max="2000" formControlName="durationHours" />
            <mat-error>A whole number between 1 and 2000</mat-error>
          </mat-form-field>
          <mat-form-field class="full-width">
            <mat-label>Description</mat-label>
            <textarea matInput rows="4" formControlName="description" maxlength="4000"></textarea>
            <mat-error>The description is required</mat-error>
          </mat-form-field>
          <mat-form-field class="full-width">
            <mat-label>Skills learned (optional)</mat-label>
            <mat-chip-grid #skillGrid>
              @for (name of skills(); track name) {
                <mat-chip-row (removed)="removeSkill(name)">
                  {{ name }}
                  <button matChipRemove type="button" [attr.aria-label]="'Remove ' + name">
                    <mat-icon>cancel</mat-icon>
                  </button>
                </mat-chip-row>
              }
              <input
                #skillField
                placeholder="Type a skill, then Enter"
                maxlength="100"
                [formControl]="skill"
                [matChipInputFor]="skillGrid"
                [matAutocomplete]="skillList"
                (matChipInputTokenEnd)="addSkill($event.value)"
              />
            </mat-chip-grid>
            <mat-autocomplete
              #skillList="matAutocomplete"
              (optionSelected)="addSkill($event.option.value)"
            >
              @for (name of shownSkills(); track name) {
                <mat-option [value]="name">{{ name }}</mat-option>
              }
            </mat-autocomplete>
            <mat-hint>Candidates who need them for a job see your training first</mat-hint>
            <mat-hint align="end">{{ skills().length }} / {{ maxSkills }}</mat-hint>
          </mat-form-field>
          <mat-form-field class="full-width">
            <mat-label>Prerequisites (optional)</mat-label>
            <textarea matInput rows="2" formControlName="prerequisites" maxlength="1000"></textarea>
          </mat-form-field></div
      ></mat-dialog-content>
      <mat-dialog-actions align="end">
        <button matButton type="button" mat-dialog-close [disabled]="save.saving()">Cancel</button>
        @if (isDraft) {
          <button
            matButton="outlined"
            type="button"
            [disabled]="save.saving()"
            (click)="submit(false)"
          >
            Save as draft
          </button>
          <button matButton="filled" type="submit" [disabled]="save.saving()">
            Submit to the admin
          </button>
        } @else {
          <button matButton="filled" type="submit" [disabled]="save.saving()">Save</button>
        }
      </mat-dialog-actions>
    </form>
  `,
})
export class TrainingDialog {
  protected readonly data = inject<Training | null>(MAT_DIALOG_DATA);
  private readonly api = inject(TrainingsApi);
  private readonly fb = inject(FormBuilder);
  protected readonly save = new DialogSave();
  protected readonly isDraft = !this.data || this.data.status === 'DRAFT';
  /** Set after the first save: if "submit" fails, the next try does not create a second training. */
  private savedId = this.data?.id;

  private readonly text = [Validators.required, Validators.pattern(/\S/)];

  protected readonly form = this.fb.nonNullable.group({
    title: [this.data?.title ?? '', this.text],
    category: [this.data?.category ?? '', this.text],
    durationHours: [
      this.data?.durationHours ?? 20,
      [Validators.required, Validators.min(1), Validators.max(2000), Validators.pattern(/^\d+$/)],
    ],
    description: [this.data?.description ?? '', this.text],
    prerequisites: [this.data?.prerequisites ?? ''],
  });

  // The suggestions are only a help: the form works without them.
  private readonly categories = toSignal(this.api.categories().pipe(catchError(() => of([]))), {
    initialValue: [] as string[],
  });
  private readonly typedCategory = toSignal(this.form.controls.category.valueChanges, {
    initialValue: '',
  });
  protected readonly shownCategories = computed(() => matching(this.categories(), this.typedCategory()));

  protected readonly maxSkills = 15;
  protected readonly skills = signal<string[]>(this.data?.skills ?? []);
  protected readonly skill = this.fb.nonNullable.control('');
  private readonly skillField = viewChild<ElementRef<HTMLInputElement>>('skillField');
  private readonly knownSkills = toSignal(
    inject(CandidatesApi)
      .listKnownSkills()
      .pipe(
        switchMap((list) => of(list.map((s) => s.name))),
        catchError(() => of([])),
      ),
    { initialValue: [] as string[] },
  );
  private readonly typedSkill = toSignal(this.skill.valueChanges, { initialValue: '' });
  protected readonly shownSkills = computed(() =>
    this.typedSkill().trim()
      ? matching(this.knownSkills(), this.typedSkill()).filter((name) => !this.hasSkill(name))
      : [],
  );

  protected addSkill(text: string): void {
    const typed = text.trim();
    if (typed && !this.hasSkill(typed) && this.skills().length < this.maxSkills) {
      const known = this.knownSkills().find((name) => name.toLowerCase() === typed.toLowerCase());
      this.skills.update((list) => [...list, known ?? typed]);
    }
    this.skill.setValue('');
    const field = this.skillField()?.nativeElement;
    if (field) field.value = '';
  }

  protected removeSkill(name: string): void {
    this.skills.update((list) => list.filter((s) => s !== name));
  }

  private hasSkill(name: string): boolean {
    return this.skills().some((s) => s.toLowerCase() === name.toLowerCase());
  }

  submit(toAdmin: boolean): void {
    this.addSkill(this.skill.value); // a skill was typed, but Enter was forgotten
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.form.markAllAsDirty();
      return;
    }
    const value = this.form.getRawValue();
    const body: TrainingRequest = {
      ...value,
      prerequisites: value.prerequisites.trim() || null,
      skills: this.skills(),
    };
    const saved = this.savedId
      ? this.api.updateTraining(this.savedId, body)
      : this.api.createTraining(body);
    this.save.run(
      saved.pipe(
        tap((training) => (this.savedId = training.id)),
        switchMap((training) => (toAdmin ? this.api.submit(training.id) : of(training))),
      ),
    );
  }
}

/** The names that contain what is typed, at most 8. */
function matching(names: string[], typed: string): string[] {
  const text = typed.trim().toLowerCase();
  return names.filter((name) => name.toLowerCase().includes(text)).slice(0, 8);
}
