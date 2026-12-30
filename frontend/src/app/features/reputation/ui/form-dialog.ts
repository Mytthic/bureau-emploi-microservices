import { Component, inject, signal } from '@angular/core';
import {
  FormControl,
  FormGroup,
  ReactiveFormsModule,
  ValidatorFn,
  Validators,
} from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { Observable } from 'rxjs';
import { Candidates } from '../services/candidates';
import { Companies } from '../services/companies';
import { CandidatePicker } from './candidate-picker';
import { CompanyPicker } from './company-picker';
import { StarRating } from './star-rating';

export type FormValue = Record<string, string | number | boolean>;

/** One field of the form. The rules (required, maxLength) are the same as in the Java DTO. */
export interface FormField {
  key: string;
  label: string;
  type: 'text' | 'textarea' | 'company' | 'candidate' | 'select' | 'checkbox' | 'rating';
  required?: boolean;
  maxLength?: number;
  hint?: string;
  /** The text must match it (an empty one is accepted). The message is shown under the field. */
  pattern?: { regex: RegExp; message: string };
  value?: string | number | boolean;
  /** For 'select'. */
  options?: { value: string; label: string }[];
}

export interface FormDialogData {
  title: string;
  message?: string;
  fields: FormField[];
  confirmText: string;
  /** true = red confirm button. */
  danger?: boolean;
  /** The call to the backend. The dialog closes only if it succeeds, so no text is ever lost. */
  submit: (value: FormValue) => Observable<unknown>;
}

/** Refuses a text made only of spaces, like @NotBlank in Java. */
const notBlank: ValidatorFn = (control) =>
  String(control.value ?? '').trim() ? null : { required: true };

/**
 * One dialog for ALL the small forms of MS5 (write a review, reject, reply, resolve...).
 * A page only describes the fields. It is opened with FormDialogService, never directly.
 */
@Component({
  selector: 'app-form-dialog',
  imports: [
    ReactiveFormsModule,
    MatButtonModule,
    MatCheckboxModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    CandidatePicker,
    CompanyPicker,
    StarRating,
  ],
  templateUrl: './form-dialog.html',
  styles: `
    .fields {
      display: flex;
      flex-direction: column;
      gap: 12px;
      padding-top: 8px;
    }
    .message {
      margin: 0 0 12px;
    }
    .rating-label {
      color: var(--mat-sys-on-surface-variant);
      font: var(--mat-sys-body-medium);
    }
    .field-error {
      color: var(--mat-sys-error);
      font: var(--mat-sys-body-small);
    }
  `,
})
export class FormDialog {
  protected readonly data = inject<FormDialogData>(MAT_DIALOG_DATA);
  private readonly companies = inject(Companies);
  private readonly candidates = inject(Candidates);
  private readonly dialogRef = inject<MatDialogRef<FormDialog, unknown>>(MatDialogRef);

  protected readonly saving = signal(false);
  protected readonly form = new FormGroup(
    Object.fromEntries(this.data.fields.map((field) => [field.key, this.controlFor(field)])),
  );

  protected send(): void {
    this.form.markAllAsTouched(); // shows the messages under the wrong fields
    this.form.markAllAsDirty();
    if (this.form.invalid || this.saving()) return;

    this.saving.set(true);
    this.dialogRef.disableClose = true;
    this.data.submit(this.cleanValue()).subscribe({
      next: (result) => this.dialogRef.close(result ?? true),
      // The message is shown by the HTTP error interceptor; the form stays open to try again.
      error: () => {
        this.saving.set(false);
        this.dialogRef.disableClose = false;
      },
    });
  }

  protected errorOf(field: FormField): string {
    const errors = this.form.get(field.key)?.errors;
    if (!errors) return '';
    if (errors['min']) return 'Choose from 1 to 5 stars';
    if (errors['required']) return `${field.label} is required`;
    if (errors['pattern']) return field.pattern!.message;
    return `Maximum ${field.maxLength} characters`;
  }

  private controlFor(field: FormField): FormControl {
    if (field.type === 'checkbox') {
      return new FormControl(field.value ?? false, { nonNullable: true });
    }
    if (field.type === 'rating') {
      return new FormControl(field.value ?? 0, {
        nonNullable: true,
        validators: Validators.min(1),
      });
    }
    const validators: ValidatorFn[] = [];
    if (field.required) validators.push(notBlank);
    if (field.maxLength) validators.push(Validators.maxLength(field.maxLength));
    if (field.pattern) validators.push(Validators.pattern(field.pattern.regex));
    if (field.type === 'company') {
      // The value is the id of a company of the list, not the letters typed by the user.
      validators.push((c) =>
        !c.value || this.companies.nameOf(c.value) ? null : { company: true },
      );
    }
    if (field.type === 'candidate') {
      validators.push((c) =>
        !c.value || this.candidates.nameOf(c.value) ? null : { candidate: true },
      );
    }
    return new FormControl(field.value ?? '', { nonNullable: true, validators });
  }

  /** Trims the texts and leaves out the empty ones. */
  private cleanValue(): FormValue {
    const result: FormValue = {};
    for (const [key, raw] of Object.entries(this.form.getRawValue())) {
      const value = typeof raw === 'string' ? raw.trim() : raw;
      if (value !== '') result[key] = value as string | number | boolean;
    }
    return result;
  }
}
