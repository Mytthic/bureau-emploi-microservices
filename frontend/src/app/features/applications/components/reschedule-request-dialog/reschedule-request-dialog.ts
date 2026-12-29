import { Component, inject } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';

export interface RescheduleRequestResult {
  reason: string | null;
  /** "2027-01-05T14:00:00" or null */
  proposedAt: string | null;
}

function futureOrEmpty(control: AbstractControl): ValidationErrors | null {
  const value = control.value as string;
  if (!value) return null;
  return new Date(value).getTime() > Date.now() ? null : { past: true };
}

/** The candidate asks the recruiter for another date (reason and proposed date are optional). */
@Component({
  selector: 'app-reschedule-request-dialog',
  imports: [ReactiveFormsModule, MatDialogModule, MatButtonModule, MatFormFieldModule, MatInputModule],
  template: `
    <h2 mat-dialog-title>Ask for another date</h2>
    <form [formGroup]="form" (ngSubmit)="submit()">
      <mat-dialog-content class="form-grid">
        <p class="full-width">The recruiter will see your request and choose a new date.</p>
        <mat-form-field class="full-width">
          <mat-label>Reason (optional)</mat-label>
          <textarea matInput formControlName="reason" rows="3" placeholder="I have an exam that day"></textarea>
          @if (form.controls.reason.hasError('maxlength')) {
            <mat-error>At most 1000 characters</mat-error>
          }
        </mat-form-field>
        <mat-form-field class="full-width">
          <mat-label>Date that suits you (optional)</mat-label>
          <input matInput type="datetime-local" formControlName="proposedAt" />
          @if (form.controls.proposedAt.hasError('past')) {
            <mat-error>Must be in the future</mat-error>
          }
        </mat-form-field>
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button matButton type="button" mat-dialog-close>Cancel</button>
        <button matButton="filled" type="submit" [disabled]="form.invalid">Send the request</button>
      </mat-dialog-actions>
    </form>
  `,
})
export class RescheduleRequestDialog {
  private readonly dialogRef = inject(MatDialogRef<RescheduleRequestDialog, RescheduleRequestResult>);
  private readonly fb = inject(FormBuilder);

  protected readonly form = this.fb.nonNullable.group({
    reason: ['', [Validators.maxLength(1000)]],
    proposedAt: ['', [futureOrEmpty]],
  });

  protected submit(): void {
    if (this.form.invalid) return;
    const v = this.form.getRawValue();
    this.dialogRef.close({
      reason: v.reason.trim() || null,
      proposedAt: v.proposedAt ? (v.proposedAt.length === 16 ? v.proposedAt + ':00' : v.proposedAt) : null,
    });
  }
}
