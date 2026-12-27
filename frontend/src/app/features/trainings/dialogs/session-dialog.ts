import { Component, inject } from '@angular/core';
import {
  AbstractControl,
  FormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { provideNativeDateAdapter } from '@angular/material/core';
import { MatDatepickerModule } from '@angular/material/datepicker';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import {
  MODE_LABELS,
  SessionMode,
  SessionRequest,
  Training,
  toIsoDate,
} from '../models/training.model';

/** Same rule as the backend: a place is required, except online. */
function locationRequired(group: AbstractControl): ValidationErrors | null {
  const { mode, location } = group.value as { mode: SessionMode; location: string };
  return mode !== 'ONLINE' && !location?.trim() ? { locationRequired: true } : null;
}

/** Plan a session of an approved or published training. Closes with a SessionRequest. */
@Component({
  selector: 'app-session-dialog',
  imports: [
    ReactiveFormsModule,
    MatButtonModule,
    MatDatepickerModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
  ],
  providers: [provideNativeDateAdapter()],
  template: `
    <h2 mat-dialog-title>Plan a session</h2>
    <form [formGroup]="form" (ngSubmit)="save()">
      <mat-dialog-content
        ><div class="form-grid">
          <p class="hint full-width">{{ training.title }}</p>
          <mat-form-field>
            <mat-label>Start date</mat-label>
            <input matInput [matDatepicker]="start" [min]="today" formControlName="startDate" />
            <mat-datepicker-toggle matIconSuffix [for]="start" />
            <mat-datepicker #start />
            <mat-error>Choose today or a later day</mat-error>
          </mat-form-field>
          <mat-form-field>
            <mat-label>End date</mat-label>
            <input
              matInput
              [matDatepicker]="end"
              [min]="form.controls.startDate.value ?? today"
              formControlName="endDate"
            />
            <mat-datepicker-toggle matIconSuffix [for]="end" />
            <mat-datepicker #end />
            <mat-error>The end cannot be before the start</mat-error>
          </mat-form-field>
          <mat-form-field>
            <mat-label>Seats</mat-label>
            <input matInput type="number" min="1" max="1000" formControlName="capacity" />
            <mat-error>A whole number between 1 and 1000</mat-error>
          </mat-form-field>
          <mat-form-field>
            <mat-label>Mode</mat-label>
            <mat-select formControlName="mode">
              @for (mode of modes; track mode[0]) {
                <mat-option [value]="mode[0]">{{ mode[1] }}</mat-option>
              }
            </mat-select>
          </mat-form-field>
          <mat-form-field class="full-width" subscriptSizing="dynamic">
            <mat-label>{{
              form.controls.mode.value === 'ONLINE' ? 'Link or place (optional)' : 'Place'
            }}</mat-label>
            <input matInput formControlName="location" maxlength="255" />
          </mat-form-field>
          @if (form.hasError('locationRequired') && form.controls.location.touched) {
            <p class="missing full-width" role="alert">The place is required, except online</p>
          }
        </div></mat-dialog-content
      >
      <mat-dialog-actions align="end">
        <button matButton type="button" mat-dialog-close>Cancel</button>
        <button matButton="filled" type="submit">Plan the session</button>
      </mat-dialog-actions>
    </form>
  `,
  styles: `
    .missing {
      margin: 4px 16px 0;
      color: var(--mat-sys-error);
      font: var(--mat-sys-body-small);
    }
  `,
})
export class SessionDialog {
  private readonly ref = inject<MatDialogRef<SessionDialog, SessionRequest>>(MatDialogRef);
  protected readonly training = inject<Training>(MAT_DIALOG_DATA);
  private readonly fb = inject(FormBuilder);

  protected readonly today = new Date(new Date().setHours(0, 0, 0, 0));
  protected readonly modes = Object.entries(MODE_LABELS);

  protected readonly form = this.fb.nonNullable.group(
    {
      startDate: [null as Date | null, Validators.required],
      endDate: [null as Date | null, Validators.required],
      capacity: [
        20,
        [Validators.required, Validators.min(1), Validators.max(1000), Validators.pattern(/^\d+$/)],
      ],
      mode: ['ONSITE' as SessionMode],
      location: [''],
    },
    { validators: locationRequired },
  );

  save(): void {
    const { startDate, endDate, capacity, mode, location } = this.form.getRawValue();
    if (this.form.invalid || !startDate || !endDate) {
      this.form.markAllAsTouched();
      return;
    }
    this.ref.close({
      startDate: toIsoDate(startDate),
      endDate: toIsoDate(endDate),
      capacity,
      mode,
      location: location.trim() || null,
    });
  }
}
