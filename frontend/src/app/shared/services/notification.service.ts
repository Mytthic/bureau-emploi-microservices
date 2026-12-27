import { Injectable, inject } from '@angular/core';
import { MatSnackBar } from '@angular/material/snack-bar';

/**
 * Short messages at the bottom of the screen ("snackbars").
 *   notify.success('Review sent');
 *   notify.error('Something went wrong');
 */
@Injectable({ providedIn: 'root' })
export class NotificationService {
  private readonly snackBar = inject(MatSnackBar);

  success(message: string): void {
    this.snackBar.open(message, 'OK', { duration: 3000, panelClass: 'snack-success' });
  }

  error(message: string): void {
    this.snackBar.open(message, 'Close', { duration: 6000, panelClass: 'snack-error' });
  }

  info(message: string): void {
    this.snackBar.open(message, 'OK', { duration: 4000 });
  }
}
