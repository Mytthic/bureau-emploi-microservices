import { Injectable, inject } from '@angular/core';
import { MatDialog } from '@angular/material/dialog';
import { Observable, filter } from 'rxjs';
import { FormDialog, FormDialogData } from './form-dialog';

/**
 * Opens a form in a dialog and emits the answer of the backend once it is saved.
 * Nothing is emitted when the user cancels.
 *
 *   this.forms.open<Review>({ title: 'Reply', fields: [...], confirmText: 'Publish',
 *     submit: (v) => this.api.replyToReview(id, v['response'] as string) })
 *     .subscribe(() => this.load());
 */
@Injectable({ providedIn: 'root' })
export class FormDialogService {
  private readonly dialog = inject(MatDialog);

  open<T>(data: FormDialogData): Observable<T> {
    // A company that is already chosen doesn't get the cursor: its list would open over the form.
    const first = data.fields[0];
    const chosen = first?.value && (first.type === 'company' || first.type === 'candidate');
    const autoFocus = chosen ? 'first-heading' : 'first-tabbable';
    return this.dialog
      .open<FormDialog, FormDialogData, T>(FormDialog, { data, width: '560px', autoFocus })
      .afterClosed()
      .pipe(filter((result): result is T => result !== undefined));
  }
}
