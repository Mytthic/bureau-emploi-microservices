import { Component, inject, input } from '@angular/core';
import { MatIconButton } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { NotificationService } from '@shared/services/notification.service';

/**
 * The id of a company, a candidate... shown in short, with a button to copy the full value.
 *   <app-reference [value]="review.recruiterId" />
 *
 * TODO integration: show the real name from MS1 / MS2 instead of the id.
 */
@Component({
  selector: 'app-reference',
  imports: [MatIconButton, MatIconModule],
  template: `
    <code [title]="value()">{{ full() ? value() : value().slice(0, 8) }}</code>
    <button matIconButton type="button" aria-label="Copy the full reference" (click)="copy()">
      <mat-icon>content_copy</mat-icon>
    </button>
  `,
  styles: `
    :host {
      display: inline-flex;
      align-items: center;
      gap: 2px;
      max-width: 100%;
    }
    code {
      overflow-wrap: anywhere;
    }
    button {
      --mat-icon-button-state-layer-size: 32px;
      --mat-icon-button-icon-size: 16px;
      width: 32px;
      height: 32px;
      padding: 8px;
    }
    mat-icon {
      width: 16px;
      height: 16px;
      font-size: 16px;
    }
  `,
})
export class Reference {
  private readonly notify = inject(NotificationService);
  readonly value = input.required<string>();
  /** true = show the whole id. */
  readonly full = input(false, { transform: (v: boolean | '') => v === '' || v });

  protected copy(): void {
    navigator.clipboard.writeText(this.value()).then(
      () => this.notify.success('Reference copied'),
      () => this.notify.error('Could not copy the reference'),
    );
  }
}
