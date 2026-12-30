import { Component, computed, input } from '@angular/core';

/** The colours a status can have. */
export type BadgeTone = 'success' | 'warning' | 'danger' | 'neutral' | 'info';

/**
 * Colour of each status used by the services. One shared list = the same status has the
 * same colour on every page. Add your service's statuses here if they are missing.
 */
const STATUS_TONES: Record<string, BadgeTone> = {
  // green: finished well / visible
  APPROVED: 'success',
  VERIFIED: 'success',
  PUBLISHED: 'success',
  ACTIVE: 'success',
  ACCEPTED: 'success',
  RESOLVED: 'success',
  // orange: waiting for someone
  PENDING: 'warning',
  PENDING_CONFIRMATION: 'warning',
  SUBMITTED: 'warning',
  UNDER_REVIEW: 'warning',
  IN_MEDIATION: 'warning',
  SCHEDULED: 'info',
  OPEN: 'info',
  // MS3 application-service
  SHORTLISTED: 'info',
  INTERVIEWING: 'info',
  CONFIRMED: 'info',
  COMPLETED: 'success',
  WITHDRAWN: 'neutral',
  RESCHEDULE_REQUESTED: 'warning',
  // red: refused / problem
  REJECTED: 'danger',
  DISPUTED: 'danger',
  ESCALATED: 'danger',
  CANCELLED: 'danger',
  // grey: archived
  CLOSED: 'neutral',
  EXPIRED: 'neutral',
  DRAFT: 'neutral',
};

/**
 * A coloured pill for a status.
 *   <app-status-badge status="PENDING" />          -> orange "Pending"
 *   <app-status-badge status="X" tone="success" /> -> force a colour
 */
@Component({
  selector: 'app-status-badge',
  template: `<span class="badge" [class]="'badge badge--' + resolvedTone()">{{ label() }}</span>`,
  styles: `
    .badge {
      display: inline-block;
      padding: 2px 10px;
      border-radius: 999px;
      font: var(--mat-sys-label-medium);
      white-space: nowrap;
    }
    .badge--success {
      background: var(--app-success-container);
      color: var(--app-on-success-container);
    }
    .badge--warning {
      background: var(--app-warning-container);
      color: var(--app-on-warning-container);
    }
    .badge--danger {
      background: var(--mat-sys-error-container);
      color: var(--mat-sys-on-error-container);
    }
    .badge--info {
      background: var(--mat-sys-primary-container);
      color: var(--mat-sys-on-primary-container);
    }
    .badge--neutral {
      background: var(--mat-sys-surface-container-highest);
      color: var(--mat-sys-on-surface-variant);
    }
  `,
})
export class StatusBadge {
  readonly status = input.required<string>();
  readonly tone = input<BadgeTone>();

  readonly resolvedTone = computed(() => this.tone() ?? STATUS_TONES[this.status()] ?? 'neutral');

  /** PENDING_CONFIRMATION -> "Pending confirmation" */
  readonly label = computed(() => {
    const text = this.status().replaceAll('_', ' ').toLowerCase();
    return text.charAt(0).toUpperCase() + text.slice(1);
  });
}
