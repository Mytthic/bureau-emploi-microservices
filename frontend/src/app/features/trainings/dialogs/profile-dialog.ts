import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { Trainer, TrainerRequest } from '../models/training.model';

/** Form of the trainer profile. Closes with a TrainerRequest, or nothing if cancelled. */
@Component({
  selector: 'app-profile-dialog',
  imports: [
    ReactiveFormsModule,
    MatButtonModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
  ],
  template: `
    <h2 mat-dialog-title>My trainer profile</h2>
    <form [formGroup]="form" (ngSubmit)="save()">
      <mat-dialog-content
        ><div class="form-grid">
          <mat-form-field>
            <mat-label>First name</mat-label>
            <input matInput formControlName="firstName" maxlength="100" />
            <mat-error>The first name is required</mat-error>
          </mat-form-field>
          <mat-form-field>
            <mat-label>Last name</mat-label>
            <input matInput formControlName="lastName" maxlength="100" />
            <mat-error>The last name is required</mat-error>
          </mat-form-field>
          <mat-form-field class="full-width">
            <mat-label>Specialty</mat-label>
            <input matInput formControlName="specialty" maxlength="150" placeholder="e.g. Java" />
            <mat-error>The specialty is required</mat-error>
          </mat-form-field>
          <mat-form-field class="full-width">
            <mat-label>Qualification (optional)</mat-label>
            <input matInput formControlName="qualification" maxlength="255" />
          </mat-form-field></div
      ></mat-dialog-content>
      <mat-dialog-actions align="end">
        <button matButton type="button" mat-dialog-close>Cancel</button>
        <button matButton="filled" type="submit">Save</button>
      </mat-dialog-actions>
    </form>
  `,
})
export class ProfileDialog {
  private readonly ref = inject<MatDialogRef<ProfileDialog, TrainerRequest>>(MatDialogRef);
  private readonly data = inject<Partial<Trainer>>(MAT_DIALOG_DATA);
  private readonly fb = inject(FormBuilder);

  // \S = at least one character that is not a space
  private readonly text = [Validators.required, Validators.pattern(/\S/)];

  protected readonly form = this.fb.nonNullable.group({
    firstName: [this.data.firstName ?? '', this.text],
    lastName: [this.data.lastName ?? '', this.text],
    specialty: [this.data.specialty ?? '', this.text],
    qualification: [this.data.qualification ?? ''],
  });

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.form.markAllAsDirty();
      return;
    }
    const value = this.form.getRawValue();
    this.ref.close({ ...value, qualification: value.qualification.trim() || null });
  }
}
