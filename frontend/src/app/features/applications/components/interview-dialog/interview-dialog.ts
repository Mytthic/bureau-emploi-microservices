import { Component, inject } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { INTERVIEW_MODE_LABELS, Interview, InterviewMode } from '../../models/application.model';

export interface InterviewDialogData {
  /** Present = reschedule this interview. */
  interview?: Interview;
}

export interface InterviewDialogResult {
  /** Local date-time as the API expects it: "2026-12-30T10:00:00" */
  scheduledAt: string;
  durationMinutes: number;
  mode: InterviewMode;
  /** null = a Jitsi Meet room is created automatically (VIDEO), or no link (other modes). */
  meetingLink: string | null;
}

/** The date must be in the future (same rule as the backend, @Future). */
function futureDate(control: AbstractControl): ValidationErrors | null {
  const value = control.value as string;
  if (!value) return null;
  return new Date(value).getTime() > Date.now() ? null : { past: true };
}

/** Form to plan an interview, or to move it to another date. */
@Component({
  selector: 'app-interview-dialog',
  imports: [ReactiveFormsModule, MatDialogModule, MatButtonModule, MatFormFieldModule, MatInputModule, MatSelectModule],
  template: `
    <h2 mat-dialog-title>{{ rescheduling ? 'Reschedule the interview' : 'Plan an interview' }}</h2>
    <form [formGroup]="form" (ngSubmit)="submit()">
      <mat-dialog-content class="form-grid">
        <mat-form-field class="full-width">
          <mat-label>Date and time</mat-label>
          <input matInput type="datetime-local" formControlName="scheduledAt" />
          @if (form.controls.scheduledAt.hasError('past')) {
            <mat-error>Must be in the future</mat-error>
          } @else if (form.controls.scheduledAt.hasError('required')) {
            <mat-error>Required</mat-error>
          }
        </mat-form-field>

        <mat-form-field>
          <mat-label>Duration (minutes)</mat-label>
          <input matInput type="number" min="1" max="480" formControlName="durationMinutes" />
          @if (form.controls.durationMinutes.invalid) {
            <mat-error>Between 1 and 480 minutes</mat-error>
          }
        </mat-form-field>

        <mat-form-field>
          <mat-label>Mode</mat-label>
          <mat-select formControlName="mode">
            @for (m of modes; track m) {
              <mat-option [value]="m">{{ modeLabels[m] }}</mat-option>
            }
          </mat-select>
        </mat-form-field>

        @if (form.controls.mode.value === 'VIDEO') {
          <mat-form-field class="full-width">
            <mat-label>Meeting link (optional)</mat-label>
            <input matInput formControlName="meetingLink" placeholder="https://meet.google.com/abc-defg-hij" />
            <mat-hint>Empty = a Jitsi Meet room is created for you. Or paste your Google Meet link.</mat-hint>
            @if (form.controls.meetingLink.hasError('pattern')) {
              <mat-error>Must be an https:// link</mat-error>
            }
          </mat-form-field>
        }

        @if (rescheduling) {
          <p class="full-width hint">The candidate will have to confirm the new date.</p>
        }
      </mat-dialog-content>

      <mat-dialog-actions align="end">
        <button matButton type="button" mat-dialog-close>Cancel</button>
        <button matButton="filled" type="submit" [disabled]="form.invalid">
          {{ rescheduling ? 'Reschedule' : 'Plan' }}
        </button>
      </mat-dialog-actions>
    </form>
  `,
})
export class InterviewDialog {
  private readonly data = inject<InterviewDialogData>(MAT_DIALOG_DATA, { optional: true }) ?? {};
  private readonly dialogRef = inject(MatDialogRef<InterviewDialog, InterviewDialogResult>);
  private readonly fb = inject(FormBuilder);

  protected readonly rescheduling = !!this.data.interview;
  protected readonly modes = Object.keys(INTERVIEW_MODE_LABELS) as InterviewMode[];
  protected readonly modeLabels = INTERVIEW_MODE_LABELS;

  protected readonly form = this.fb.nonNullable.group({
    // <input type="datetime-local"> works with "2026-12-30T10:00" (no seconds)
    scheduledAt: [this.data.interview?.scheduledAt.slice(0, 16) ?? '', [Validators.required, futureDate]],
    durationMinutes: [
      this.data.interview?.durationMinutes ?? 45,
      [Validators.required, Validators.min(1), Validators.max(480)],
    ],
    mode: [this.data.interview?.mode ?? ('VIDEO' as InterviewMode), Validators.required],
    meetingLink: [this.data.interview?.meetingLink ?? '', [Validators.pattern(/^https:\/\/\S+$/)]],
  });

  protected submit(): void {
    if (this.form.invalid) return;
    const v = this.form.getRawValue();
    this.dialogRef.close({
      scheduledAt: v.scheduledAt.length === 16 ? v.scheduledAt + ':00' : v.scheduledAt,
      durationMinutes: Number(v.durationMinutes),
      mode: v.mode,
      meetingLink: v.mode === 'VIDEO' && v.meetingLink.trim() ? v.meetingLink.trim() : null,
    });
  }
}
