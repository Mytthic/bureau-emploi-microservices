import { Component, computed, input } from '@angular/core';

/** The colours of the theme: a company always keeps the same one. */
const COLOURS = ['primary', 'success', 'warning', 'pink', 'secondary'];

/** "Tunis Digital Services" -> "TD", "TechSolutions" -> "TS", "esprit" -> "ES". */
export function initials(company: string): string {
  const words = company
    .replace(/(\p{Ll})(\p{Lu})/gu, '$1 $2')
    .split(/[^\p{L}\p{N}]+/u)
    .filter(Boolean);
  const letters = words.length > 1 ? words[0][0] + words[1][0] : (words[0] ?? '?').slice(0, 2);
  return letters.toUpperCase();
}

/** A coloured square with the initials of the company, in the place of its logo. */
@Component({
  selector: 'app-company-logo',
  template: `{{ letters() }}`,
  styles: `
    :host {
      display: grid;
      flex-shrink: 0;
      place-items: center;
      width: 44px;
      height: 44px;
      border-radius: 12px;
      font: var(--mat-sys-title-medium);
      font-weight: 650;
      background: var(--mat-sys-primary-container);
      color: var(--mat-sys-on-primary-container);
    }
    :host(.success) {
      background: var(--app-success-container);
      color: var(--app-on-success-container);
    }
    :host(.warning) {
      background: var(--app-warning-container);
      color: var(--app-on-warning-container);
    }
    :host(.pink) {
      background: var(--mat-sys-error-container);
      color: var(--mat-sys-on-error-container);
    }
    :host(.secondary) {
      background: var(--mat-sys-secondary-container);
      color: var(--mat-sys-on-secondary-container);
    }
  `,
  host: { 'aria-hidden': 'true', '[class]': 'colour()' },
})
export class CompanyLogo {
  readonly company = input.required<string>();
  protected readonly letters = computed(() => initials(this.company()));
  protected readonly colour = computed(() => {
    const sum = [...this.company().toLowerCase()].reduce((total, c) => total * 31 + c.charCodeAt(0), 7);
    return COLOURS[(sum % 9973) % COLOURS.length];
  });
}
