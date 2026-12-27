import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { Application, ApplicationRequest } from '../../models/application.model';

/** A UUID like 3f2a1b4c-0000-1111-2222-333344445555 */
const UUID_PATTERN = /^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$/;

export interface ApplicationFormData {
  /** Missing = new application. Present = edit this one (job offer cannot change). */
  application?: Application;
}

/**
 * Form to apply to a job offer, or to edit an application that is still SUBMITTED.
 * Returns the request body when the user clicks the button, or undefined if cancelled.
 *
 * Until MS1 (CVs) and MS2 (job offers) have their pages, the identifiers are typed by hand.
 */
@Component({
  selector: 'app-application-form-dialog',
  imports: [ReactiveFormsModule, MatDialogModule, MatButtonModule, MatFormFieldModule, MatInputModule],
  template: `
    <h2 mat-dialog-title>{{ editing ? 'Edit my application' : 'Apply to a job offer' }}</h2>
    <form [formGroup]="form" (ngSubmit)="submit()">
      <mat-dialog-content class="form-grid">
        <mat-form-field class="full-width">
          <mat-label>Job offer id</mat-label>
          <input matInput formControlName="jobOfferId" placeholder="11111111-1111-1111-1111-111111111111" />
          @if (form.controls.jobOfferId.hasError('pattern')) {
            <mat-error>Must be a UUID (36 characters)</mat-error>
          } @else if (form.controls.jobOfferId.hasError('required')) {
            <mat-error>Required</mat-error>
          }
        </mat-form-field>

        <mat-form-field class="full-width">
          <mat-label>CV id</mat-label>
          <input matInput formControlName="cvId" placeholder="22222222-2222-2222-2222-222222222222" />
          @if (form.controls.cvId.hasError('pattern')) {
            <mat-error>Must be a UUID (36 characters)</mat-error>
          } @else if (form.controls.cvId.hasError('required')) {
            <mat-error>Required</mat-error>
          }
        </mat-form-field>

        <mat-form-field class="full-width">
          <mat-label>Cover letter (optional)</mat-label>
          <textarea matInput formControlName="coverLetter" rows="6"></textarea>
          <mat-hint align="end">{{ form.controls.coverLetter.value?.length ?? 0 }} / 5000</mat-hint>
          @if (form.controls.coverLetter.hasError('maxlength')) {
            <mat-error>At most 5000 characters</mat-error>
          }
        </mat-form-field>
      </mat-dialog-content>

      <mat-dialog-actions align="end">
        <button matButton type="button" mat-dialog-close>Cancel</button>
        <button matButton="filled" type="submit" [disabled]="form.invalid">
          {{ editing ? 'Save' : 'Apply' }}
        </button>
      </mat-dialog-actions>
    </form>
  `,
})
export class ApplicationFormDialog {
  private readonly data = inject<ApplicationFormData>(MAT_DIALOG_DATA, { optional: true }) ?? {};
  private readonly dialogRef = inject(MatDialogRef<ApplicationFormDialog, ApplicationRequest>);
  private readonly fb = inject(FormBuilder);

  protected readonly editing = !!this.data.application;

  protected readonly form = this.fb.nonNullable.group({
    jobOfferId: [
      { value: this.data.application?.jobOfferId ?? '', disabled: this.editing },
      [Validators.required, Validators.pattern(UUID_PATTERN)],
    ],
    cvId: [this.data.application?.cvId ?? '', [Validators.required, Validators.pattern(UUID_PATTERN)]],
    coverLetter: [this.data.application?.coverLetter ?? '', [Validators.maxLength(5000)]],
  });

  protected submit(): void {
    if (this.form.invalid) return;
    const value = this.form.getRawValue();
    const body: ApplicationRequest = {
      cvId: value.cvId.trim(),
      coverLetter: value.coverLetter.trim() || null,
    };
    if (!this.editing) body.jobOfferId = value.jobOfferId.trim();
    this.dialogRef.close(body);
  }
}
