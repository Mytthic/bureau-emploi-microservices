import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { Evaluation, Recommendation } from '../../models/application.model';

export interface EvaluationDialogData {
  /** Present = edit this evaluation. */
  evaluation?: Evaluation;
}

export interface EvaluationDialogResult {
  score: number;
  feedback: string | null;
  recommendation: Recommendation;
}

/** Score (0-100), recommendation and feedback after an interview. */
@Component({
  selector: 'app-evaluation-dialog',
  imports: [ReactiveFormsModule, MatDialogModule, MatButtonModule, MatFormFieldModule, MatInputModule, MatSelectModule],
  template: `
    <h2 mat-dialog-title>{{ editing ? 'Edit the evaluation' : 'Evaluate the interview' }}</h2>
    <form [formGroup]="form" (ngSubmit)="submit()">
      <mat-dialog-content class="form-grid">
        <mat-form-field>
          <mat-label>Score (0 - 100)</mat-label>
          <input matInput type="number" min="0" max="100" formControlName="score" />
          @if (form.controls.score.invalid) {
            <mat-error>Between 0 and 100</mat-error>
          }
        </mat-form-field>

        <mat-form-field>
          <mat-label>Recommendation</mat-label>
          <mat-select formControlName="recommendation">
            <mat-option value="RECOMMENDED">Recommended</mat-option>
            <mat-option value="NEUTRAL">Neutral</mat-option>
            <mat-option value="NOT_RECOMMENDED">Not recommended</mat-option>
          </mat-select>
        </mat-form-field>

        <mat-form-field class="full-width">
          <mat-label>Feedback (optional)</mat-label>
          <textarea matInput formControlName="feedback" rows="5"></textarea>
          @if (form.controls.feedback.hasError('maxlength')) {
            <mat-error>At most 5000 characters</mat-error>
          }
        </mat-form-field>
      </mat-dialog-content>

      <mat-dialog-actions align="end">
        <button matButton type="button" mat-dialog-close>Cancel</button>
        <button matButton="filled" type="submit" [disabled]="form.invalid">{{ editing ? 'Save' : 'Evaluate' }}</button>
      </mat-dialog-actions>
    </form>
  `,
})
export class EvaluationDialog {
  private readonly data = inject<EvaluationDialogData>(MAT_DIALOG_DATA, { optional: true }) ?? {};
  private readonly dialogRef = inject(MatDialogRef<EvaluationDialog, EvaluationDialogResult>);
  private readonly fb = inject(FormBuilder);

  protected readonly editing = !!this.data.evaluation;

  protected readonly form = this.fb.nonNullable.group({
    score: [this.data.evaluation?.score ?? 70, [Validators.required, Validators.min(0), Validators.max(100)]],
    recommendation: [this.data.evaluation?.recommendation ?? ('RECOMMENDED' as Recommendation), Validators.required],
    feedback: [this.data.evaluation?.feedback ?? '', [Validators.maxLength(5000)]],
  });

  protected submit(): void {
    if (this.form.invalid) return;
    const v = this.form.getRawValue();
    this.dialogRef.close({
      score: Number(v.score),
      recommendation: v.recommendation,
      feedback: v.feedback.trim() || null,
    });
  }
}
