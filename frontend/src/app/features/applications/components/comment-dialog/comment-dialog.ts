import { Component, inject } from '@angular/core';
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';

export interface CommentDialogData {
  title: string;
  message: string;
  confirmText: string;
  /** true = red button (reject) */
  danger?: boolean;
  /** true = the text is mandatory (e.g. the reason of a warning) */
  required?: boolean;
  /** label of the text field */
  label?: string;
}

/**
 * Asks for an optional comment before a status change (e.g. why an application is rejected).
 * Returns the comment ('' if empty) when confirmed, or undefined if cancelled.
 */
@Component({
  selector: 'app-comment-dialog',
  imports: [ReactiveFormsModule, MatDialogModule, MatButtonModule, MatFormFieldModule, MatInputModule],
  template: `
    <h2 mat-dialog-title>{{ data.title }}</h2>
    <mat-dialog-content>
      <p>{{ data.message }}</p>
      <mat-form-field class="full-width">
        <mat-label>{{ data.label ?? 'Comment (optional, visible in the history)' }}</mat-label>
        <textarea matInput [formControl]="comment" rows="4"></textarea>
        @if (comment.hasError('maxlength')) {
          <mat-error>At most 1000 characters</mat-error>
        } @else if (comment.hasError('required')) {
          <mat-error>Required</mat-error>
        }
      </mat-form-field>
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button matButton mat-dialog-close>Cancel</button>
      <button matButton="filled" [class.danger-button]="data.danger" [disabled]="comment.invalid" (click)="confirm()">
        {{ data.confirmText }}
      </button>
    </mat-dialog-actions>
  `,
})
export class CommentDialog {
  protected readonly data = inject<CommentDialogData>(MAT_DIALOG_DATA);
  private readonly dialogRef = inject(MatDialogRef<CommentDialog, string>);
  protected readonly comment = new FormControl('', {
    nonNullable: true,
    validators: this.data.required
      ? [Validators.required, Validators.pattern(/\S/), Validators.maxLength(1000)]
      : [Validators.maxLength(1000)],
  });

  protected confirm(): void {
    this.dialogRef.close(this.comment.value.trim());
  }
}
