import { Component, inject } from '@angular/core';
import {
  AbstractControl,
  FormBuilder,
  FormGroup,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { provideNativeDateAdapter } from '@angular/material/core';
import { MatDatepickerModule } from '@angular/material/datepicker';
import { MAT_DIALOG_DATA, MatDialogModule } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { DialogSave } from '@features/applications/components/dialog-save';
import { Observable } from 'rxjs';
import {
  MODE_LABELS,
  SessionMode,
  SessionRequest,
  TrainingSession,
  fromIsoDate,
  toIsoDate,
} from '../models/training.model';

export interface SessionDialogData {
  title: string;
  /** null = a new session. */
  session: TrainingSession | null;
  submit: (body: SessionRequest) => Observable<TrainingSession>;
}

/** Same rule as the backend: a place is required, except online. */
function locationRequired(group: AbstractControl): ValidationErrors | null {
  const { mode, location } = (group as FormGroup).getRawValue() as {
    mode: SessionMode;
    location: string;
  };
  return mode !== 'ONLINE' && !location?.trim() ? { locationRequired: true } : null;
}

/** Plan a session, or change it. Closes with the saved session. */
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
    <h2 mat-dialog-title>{{ session ? 'Change the session' : 'Plan a session' }}</h2>
    <form [formGroup]="form" (ngSubmit)="submit()">
      <mat-dialog-content
        ><div class="form-grid">
          <p class="hint full-width">{{ data.title }}</p>
          @if (started) {
            <p class="hint full-width">
              The session has started: only the place and the meeting link can change.
            </p>
          } @else if (session && session.seatsTaken > 0) {
            <p class="hint full-width">
              Already enrolled: {{ session.seatsTaken }}. They see the new dates in “My enrollments”.
            </p>
          }
          <mat-form-field>
            <mat-label>Start date</mat-label>
            <input matInput [matDatepicker]="start" [min]="first" [max]="last" formControlName="startDate" />
            <mat-datepicker-toggle matIconSuffix [for]="start" />
            <mat-datepicker #start />
            <mat-error>Choose a day from today, within one year</mat-error>
          </mat-form-field>
          <mat-form-field>
            <mat-label>End date</mat-label>
            <input
              matInput
              [matDatepicker]="end"
              [min]="form.controls.startDate.value ?? first"
              formControlName="endDate"
            />
            <mat-datepicker-toggle matIconSuffix [for]="end" />
            <mat-datepicker #end />
            <mat-error>The end cannot be before the start</mat-error>
          </mat-form-field>
          <mat-form-field>
            <mat-label>Seats</mat-label>
            <input matInput type="number" [min]="minSeats" max="1000" formControlName="capacity" />
            <mat-error>A whole number between {{ minSeats }} and 1000</mat-error>
          </mat-form-field>
          <mat-form-field>
            <mat-label>Mode</mat-label>
            <mat-select formControlName="mode">
              @for (mode of modes; track mode[0]) {
                <mat-option [value]="mode[0]">{{ mode[1] }}</mat-option>
              }
            </mat-select>
          </mat-form-field>
          @if (form.controls.mode.value !== 'ONLINE') {
            <mat-form-field class="full-width" subscriptSizing="dynamic">
              <mat-label>Place</mat-label>
              <input matInput formControlName="location" maxlength="255" />
            </mat-form-field>
            @if (form.hasError('locationRequired') && form.controls.location.touched) {
              <p class="missing full-width" role="alert">The place is required, except online</p>
            }
          }
          @if (form.controls.mode.value !== 'ONSITE') {
            <mat-form-field class="full-width link">
              <mat-label>Meeting link</mat-label>
              <input
                matInput
                type="url"
                formControlName="meetingLink"
                maxlength="500"
                placeholder="https://"
              />
              <mat-hint>
                Only the enrolled candidates see it. You can add it later, before the start.
              </mat-hint>
              <mat-error>The link must start with https://</mat-error>
            </mat-form-field>
          }
        </div></mat-dialog-content
      >
      <mat-dialog-actions align="end">
        <button matButton type="button" mat-dialog-close [disabled]="save.saving()">Cancel</button>
        <button matButton="filled" type="submit" [disabled]="save.saving()">
          {{ session ? 'Save' : 'Plan the session' }}
        </button>
      </mat-dialog-actions>
    </form>
  `,
  styles: `
    .link {
      margin-top: 16px;
    }
    .missing {
      margin: 4px 16px 0;
      color: var(--mat-sys-error);
      font: var(--mat-sys-body-small);
    }
  `,
})
export class SessionDialog {
  protected readonly data = inject<SessionDialogData>(MAT_DIALOG_DATA);
  protected readonly session = this.data.session;
  protected readonly started = this.session?.status === 'IN_PROGRESS';
  protected readonly minSeats = Math.max(1, this.session?.seatsTaken ?? 1);
  protected readonly save = new DialogSave();
  private readonly fb = inject(FormBuilder);

  /** Today, or the date already chosen if it has passed. */
  protected readonly first = new Date(
    Math.min(
      new Date().setHours(0, 0, 0, 0),
      this.session ? fromIsoDate(this.session.startDate).getTime() : Infinity,
    ),
  );
  protected readonly last = new Date(
    new Date().getFullYear() + 1,
    new Date().getMonth(),
    new Date().getDate(),
  );
  protected readonly modes = Object.entries(MODE_LABELS);

  protected readonly form = this.fb.nonNullable.group(
    {
      startDate: [
        this.session ? fromIsoDate(this.session.startDate) : (null as Date | null),
        Validators.required],
      endDate: [
        this.session ? fromIsoDate(this.session.endDate) : (null as Date | null),
        Validators.required],
      capacity: [
        this.session?.capacity ?? 20,
        [Validators.required, Validators.min(this.minSeats), Validators.max(1000), Validators.pattern(/^\d+$/)],
      ],
      mode: [this.session?.mode ?? ('ONSITE' as SessionMode)],
      location: [this.session?.location ?? ''],
      meetingLink: [this.session?.meetingLink ?? '', Validators.pattern(/^https:\/\/[^\s/]+\.\S+$/)],
    },
    { validators: locationRequired },
  );

  constructor() {
    if (this.started) {
      const { startDate, endDate, capacity, mode } = this.form.controls;
      [startDate, endDate, capacity, mode].forEach((control) => control.disable());
    }
  }

  submit(): void {
    const { mode } = this.form.getRawValue();
    if (mode === 'ONSITE') this.form.controls.meetingLink.setValue(''); // the field is hidden
    const { startDate, endDate, capacity, location, meetingLink } = this.form.getRawValue();
    if (this.form.invalid || !startDate || !endDate) {
      this.form.markAllAsTouched();
      this.form.markAllAsDirty();
      return;
    }
    this.save.run(
      this.data.submit({
        startDate: toIsoDate(startDate),
        endDate: toIsoDate(endDate),
        capacity,
        mode,
        location: location.trim() || null,
        meetingLink: meetingLink.trim() || null,
      }),
    );
  }
}
