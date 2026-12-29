import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { Application } from '../../models/application.model';
import { JobOffer, jobCompany } from '../../models/job-offer.model';

/** Same limit as the backend. */
const MAX_CV_SIZE = 5 * 1024 * 1024;

export interface ApplicationFormData {
  /** Present = edit this application (the job offer cannot change). */
  application?: Application;
  /** Present = apply to this offer (chosen in "Find a job"). */
  job?: JobOffer;
}

export interface ApplicationFormResult {
  coverLetter: string | null;
  /** The PDF. Required for a new application; null when editing = keep the current CV. */
  cv: File | null;
}

/** Apply to a job offer with a PDF CV, or edit an application (new letter, optionally a new PDF). */
@Component({
  selector: 'app-application-form-dialog',
  imports: [ReactiveFormsModule, MatDialogModule, MatButtonModule, MatFormFieldModule, MatIconModule, MatInputModule],
  template: `
    <h2 mat-dialog-title>{{ editing ? 'Edit my application' : 'Apply to a job offer' }}</h2>
    <form [formGroup]="form" (ngSubmit)="submit()">
      <mat-dialog-content class="form-grid">
        @if (data.job; as job) {
          <div class="full-width job">
            <mat-icon>work</mat-icon>
            <div>
              <strong>{{ job.title }}</strong>
              @if (company) {
                <div class="hint">{{ company }}</div>
              }
            </div>
          </div>
        }

        <!-- CV as a PDF -->
        <div class="full-width cv">
          <input #fileInput type="file" accept="application/pdf,.pdf" hidden (change)="pickFile($event)" />
          <button matButton="outlined" type="button" (click)="fileInput.click()">
            <mat-icon>upload_file</mat-icon> {{ editing ? 'Replace my CV (PDF)' : 'Choose my CV (PDF)' }}
          </button>
          @if (file(); as f) {
            <span class="cv__name"><mat-icon inline>picture_as_pdf</mat-icon> {{ f.name }} ({{ sizeLabel(f.size) }})</span>
          } @else if (editing && data.application?.cvFileName) {
            <span class="hint">Current CV: {{ data.application?.cvFileName }}</span>
          } @else if (!editing) {
            <span class="hint">PDF, 5 MB max. Required.</span>
          }
          @if (fileError()) {
            <div class="cv__error">{{ fileError() }}</div>
          }
        </div>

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
        <button matButton="filled" type="submit" [disabled]="!canSubmit()">
          {{ editing ? 'Save' : 'Apply' }}
        </button>
      </mat-dialog-actions>
    </form>
  `,
  styles: `
    .job,
    .cv {
      display: flex;
      align-items: center;
      gap: 12px;
      flex-wrap: wrap;
      margin-bottom: 12px;
    }
    .job mat-icon {
      color: var(--mat-sys-primary);
    }
    .cv__name {
      display: inline-flex;
      align-items: center;
      gap: 4px;
    }
    .cv__error {
      width: 100%;
      color: var(--mat-sys-error);
      font: var(--mat-sys-body-small);
    }
    .hint {
      color: var(--mat-sys-on-surface-variant);
      font: var(--mat-sys-body-small);
    }
  `,
})
export class ApplicationFormDialog {
  protected readonly data = inject<ApplicationFormData>(MAT_DIALOG_DATA, { optional: true }) ?? {};
  private readonly dialogRef = inject(MatDialogRef<ApplicationFormDialog, ApplicationFormResult>);
  private readonly fb = inject(FormBuilder);

  protected readonly editing = !!this.data.application;
  protected readonly company = this.data.job ? jobCompany(this.data.job) : '';

  protected readonly file = signal<File | null>(null);
  protected readonly fileError = signal<string | null>(null);

  protected readonly form = this.fb.nonNullable.group({
    coverLetter: [this.data.application?.coverLetter ?? '', [Validators.maxLength(5000)]],
  });

  protected pickFile(event: Event): void {
    const input = event.target as HTMLInputElement;
    const chosen = input.files?.[0] ?? null;
    input.value = ''; // allows choosing the same file again
    if (!chosen) return;
    const isPdf = chosen.type === 'application/pdf' || chosen.name.toLowerCase().endsWith('.pdf');
    if (!isPdf) {
      this.fileError.set('The CV must be a PDF file.');
      return;
    }
    if (chosen.size > MAX_CV_SIZE) {
      this.fileError.set('The CV is too large: 5 MB maximum.');
      return;
    }
    this.fileError.set(null);
    this.file.set(chosen);
  }

  protected canSubmit(): boolean {
    return this.form.valid && (this.editing || !!this.file());
  }

  protected sizeLabel(bytes: number): string {
    return bytes < 1024 * 1024 ? Math.ceil(bytes / 1024) + ' KB' : (bytes / 1024 / 1024).toFixed(1) + ' MB';
  }

  protected submit(): void {
    if (!this.canSubmit()) return;
    const value = this.form.getRawValue();
    const result: ApplicationFormResult = {
      coverLetter: value.coverLetter.trim() || null,
      cv: this.file(),
    };
    this.dialogRef.close(result);
  }
}
