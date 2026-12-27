import { Injectable, inject } from '@angular/core';
import { MatDialog } from '@angular/material/dialog';
import { Observable } from 'rxjs';
import { ConfirmDialog, ConfirmDialogData } from '@shared/ui/confirm-dialog/confirm-dialog';

/**
 * Asks "Are you sure?" before a dangerous action.
 *   this.confirm.ask({ title: 'Delete offer?', message: 'This cannot be undone.' })
 *     .subscribe(yes => { if (yes) this.delete(); });
 */
@Injectable({ providedIn: 'root' })
export class ConfirmService {
  private readonly dialog = inject(MatDialog);

  ask(data: ConfirmDialogData): Observable<boolean> {
    return this.dialog
      .open<ConfirmDialog, ConfirmDialogData, boolean>(ConfirmDialog, { data, width: '420px' })
      .afterClosed() as Observable<boolean>;
  }
}
