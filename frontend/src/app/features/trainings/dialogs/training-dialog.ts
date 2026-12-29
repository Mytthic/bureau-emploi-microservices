import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { Training, TrainingRequest } from '../models/training.model';

/** Create (data = null) or edit a training. Closes with a TrainingRequest. */
@Component({
  selector: 'app-training-dialog',
  imports: [
    ReactiveFormsModule,
    MatButtonModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
  ],
  template: `
    <h2 mat-dialog-title>{{ data ? 'Edit the training' : 'New training' }}</h2>
    <form [formGroup]="form" (ngSubmit)="save()">
      <mat-dialog-content
        ><div class="form-grid">
          @if (data?.status === 'APPROVED') {
            <p class="hint full-width">
              This training is already approved. After your changes, the admin must approve it
              again.
            </p>
          }
          <mat-form-field class="full-width">
            <mat-label>Title</mat-label>
            <input matInput formControlName="title" maxlength="150" />
            <mat-error>The title is required</mat-error>
          </mat-form-field>
          <mat-form-field>
            <mat-label>Category</mat-label>
            <input matInput formControlName="category" maxlength="100" placeholder="e.g. IT" />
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
            <mat-label>Prerequisites (optional)</mat-label>
            <textarea matInput rows="2" formControlName="prerequisites" maxlength="1000"></textarea>
          </mat-form-field></div
      ></mat-dialog-content>
      <mat-dialog-actions align="end">
        <button matButton type="button" mat-dialog-close>Cancel</button>
        <button matButton="filled" type="submit">Save</button>
      </mat-dialog-actions>
    </form>
  `,
})
export class TrainingDialog {
  private readonly ref = inject<MatDialogRef<TrainingDialog, TrainingRequest>>(MatDialogRef);
  protected readonly data = inject<Training | null>(MAT_DIALOG_DATA);
  private readonly fb = inject(FormBuilder);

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

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const value = this.form.getRawValue();
    this.ref.close({ ...value, prerequisites: value.prerequisites.trim() || null });
  }
}
