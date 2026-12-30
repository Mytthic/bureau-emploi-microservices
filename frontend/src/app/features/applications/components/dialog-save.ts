import { inject, signal } from '@angular/core';
import { MatDialogRef } from '@angular/material/dialog';
import { Observable } from 'rxjs';

/**
 * Sends the form of a dialog. The dialog closes only when the backend has accepted it:
 * after an error the text is still there, to correct it or try again.
 *
 *   protected readonly save = new DialogSave();
 *   submit() { this.save.run(this.data.submit(value)); }
 */
export class DialogSave {
  private readonly dialogRef = inject<MatDialogRef<unknown, unknown>>(MatDialogRef);
  readonly saving = signal(false);

  run(call: Observable<unknown>): void {
    if (this.saving()) return;
    this.saving.set(true);
    this.dialogRef.disableClose = true;
    call.subscribe({
      next: (result) => this.dialogRef.close(result ?? true),
      // the message is shown by the HTTP error interceptor
      error: () => {
        this.saving.set(false);
        this.dialogRef.disableClose = false;
      },
    });
  }
}
