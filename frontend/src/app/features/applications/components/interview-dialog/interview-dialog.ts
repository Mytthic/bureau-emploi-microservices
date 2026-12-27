import { Component, inject } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { Interview, InterviewMode } from '../../models/application.model';

export interface InterviewDialogData {
  /** Present = reschedule this interview. */
  interview?: Interview;
  /** Workplace of the job offer (from MS2), proposed as the place of an on-site interview. */
  defaultLocation?: string;
  /** Date proposed by the candidate in a reschedule request, used as the default new date. */
  proposedAt?: string | null;
}

export interface InterviewDialogResult {
  /** Local date-time as the API expects it: "2026-12-30T10:00:00" */
  scheduledAt: string;
  durationMinutes: number;
  mode: InterviewMode;
  /** VIDEO: own link, or null = a Jitsi Meet room is created automatically. */
  meetingLink: string | null;
  /** ON_SITE: the place (required). */
  location: string | null;
}

/** The date must be in the future (same rule as the backend, @Future). */
function futureDate(control: AbstractControl): ValidationErrors | null {
  const value = control.value as string;
  if (!value) return null;
  return new Date(value).getTime() > Date.now() ? null : { past: true };
}

/**
 * Plan an interview, or move it to another date. Two options:
 *   - Online (Meet): a Jitsi Meet room is created, or paste your Google Meet link;
 *   - On site: the place is required (proposed: the workplace of the job offer).
 */
@Component({
  selector: 'app-interview-dialog',
  imports: [
    ReactiveFormsModule,
    MatDialogModule,
    MatButtonModule,
    MatButtonToggleModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
  ],
  template: `
    <h2 mat-dialog-title>{{ rescheduling ? 'Reschedule the interview' : 'Plan an interview' }}</h2>
    <form [formGroup]="form" (ngSubmit)="submit()">
      <mat-dialog-content class="form-grid">
        <mat-button-toggle-group class="full-width mode" formControlName="mode" aria-label="Interview type">
          <mat-button-toggle value="VIDEO"><mat-icon>videocam</mat-icon> Online (Meet)</mat-button-toggle>
          <mat-button-toggle value="ON_SITE"><mat-icon>apartment</mat-icon> On site</mat-button-toggle>
        </mat-button-toggle-group>

        <mat-form-field class="full-width">
          <mat-label>Date and time</mat-label>
          <input matInput type="datetime-local" formControlName="scheduledAt" />
          @if (form.controls.scheduledAt.hasError('past')) {
            <mat-error>Must be in the future</mat-error>
          } @else if (form.controls.scheduledAt.hasError('required')) {
            <mat-error>Required</mat-error>
          }
        </mat-form-field>

        <mat-form-field class="full-width">
          <mat-label>Duration (minutes)</mat-label>
          <input matInput type="number" min="1" max="480" formControlName="durationMinutes" />
          @if (form.controls.durationMinutes.invalid) {
            <mat-error>Between 1 and 480 minutes</mat-error>
          }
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
        } @else {
          <mat-form-field class="full-width">
            <mat-label>Place of the interview</mat-label>
            <input matInput formControlName="location" placeholder="Address of the workplace" />
            @if (data.defaultLocation) {
              <mat-hint>Workplace of the job offer: {{ data.defaultLocation }}</mat-hint>
            }
            @if (form.controls.location.hasError('required')) {
              <mat-error>The place is required for an on-site interview</mat-error>
            }
          </mat-form-field>
        }

        @if (rescheduling) {
          <p class="full-width hint">The candidate will have to confirm the new date.</p>
        }
      </mat-dialog-content>

      <mat-dialog-actions align="end">
        <button matButton type="button" mat-dialog-close>Cancel</button>
        <button matButton="filled" type="submit" [disabled]="!isValid()">
          {{ rescheduling ? 'Reschedule' : 'Plan' }}
        </button>
      </mat-dialog-actions>
    </form>
  `,
  styles: `
    .mode {
      margin-bottom: 16px;
    }
    .mode mat-button-toggle {
      flex: 1;
    }
  `,
})
export class InterviewDialog {
  protected readonly data = inject<InterviewDialogData>(MAT_DIALOG_DATA, { optional: true }) ?? {};
  private readonly dialogRef = inject(MatDialogRef<InterviewDialog, InterviewDialogResult>);
  private readonly fb = inject(FormBuilder);

  protected readonly rescheduling = !!this.data.interview;

  private readonly startMode: InterviewMode = this.data.interview?.mode === 'ON_SITE' ? 'ON_SITE' : 'VIDEO';
  private readonly startDate = (this.data.proposedAt ?? this.data.interview?.scheduledAt ?? '').slice(0, 16);

  protected readonly form = this.fb.nonNullable.group({
    mode: [this.startMode, Validators.required],
    // <input type="datetime-local"> works with "2026-12-30T10:00" (no seconds)
    scheduledAt: [this.startDate, [Validators.required, futureDate]],
    durationMinutes: [
      this.data.interview?.durationMinutes ?? 45,
      [Validators.required, Validators.min(1), Validators.max(480)],
    ],
    meetingLink: [this.data.interview?.meetingLink ?? '', [Validators.pattern(/^https:\/\/\S+$/)]],
    location: [this.data.interview?.location ?? this.data.defaultLocation ?? ''],
  });

  /** Common fields + the field of the chosen option (link for Meet, place for on site). */
  protected isValid(): boolean {
    const c = this.form.controls;
    if (c.scheduledAt.invalid || c.durationMinutes.invalid) return false;
    return c.mode.value === 'VIDEO' ? c.meetingLink.valid : c.location.value.trim().length > 0;
  }

  protected submit(): void {
    if (!this.isValid()) {
      this.form.controls.location.setErrors(this.form.controls.location.value.trim() ? null : { required: true });
      return;
    }
    const v = this.form.getRawValue();
    this.dialogRef.close({
      scheduledAt: v.scheduledAt.length === 16 ? v.scheduledAt + ':00' : v.scheduledAt,
      durationMinutes: Number(v.durationMinutes),
      mode: v.mode,
      meetingLink: v.mode === 'VIDEO' && v.meetingLink.trim() ? v.meetingLink.trim() : null,
      location: v.mode === 'ON_SITE' ? v.location.trim() : null,
    });
  }
}
