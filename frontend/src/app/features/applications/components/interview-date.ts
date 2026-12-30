import { AbstractControl, ValidationErrors } from '@angular/forms';

/** Same limit as application-service (InterviewService.MAX_MONTHS_AHEAD). */
const MAX_MONTHS_AHEAD = 6;

/** The date of an interview: in the future, and in the next 6 months. An empty one is accepted here. */
export function interviewDate(control: AbstractControl): ValidationErrors | null {
  if (!control.value) return null;
  const date = new Date(control.value);
  const limit = new Date();
  limit.setMonth(limit.getMonth() + MAX_MONTHS_AHEAD);
  if (date <= new Date()) return { date: 'Must be in the future' };
  return date > limit ? { date: `In the next ${MAX_MONTHS_AHEAD} months` } : null;
}

/** "2026-12-30T10:00" (from the input) -> "2026-12-30T10:00:00" (for the API). */
export function withSeconds(date: string): string {
  return date.length === 16 ? date + ':00' : date;
}
