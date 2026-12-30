import { describe, expect, it } from 'vitest';
import { Training, fromIsoDate, shownStatus, toIsoDate, toneOf } from './training.model';

describe('training model', () => {
  it('keeps the local day, even late in the evening', () => {
    expect(toIsoDate(new Date(2027, 0, 5, 23, 59))).toBe('2027-01-05');
    expect(toIsoDate(new Date(2027, 11, 31, 0, 0))).toBe('2027-12-31');
  });

  it('reads the day it has written', () => {
    expect(toIsoDate(fromIsoDate('2027-03-28'))).toBe('2027-03-28');
  });

  it('shows a draft with a reason as refused', () => {
    const draft = { status: 'DRAFT', rejectionReason: null } as Training;
    expect(shownStatus(draft)).toBe('DRAFT');
    expect(shownStatus({ ...draft, rejectionReason: 'Too short' })).toBe('REFUSED');
  });

  it('gives a colour to our own statuses and leaves the others to the shared badge', () => {
    expect(toneOf('FAILED')).toBe('danger');
    expect(toneOf('PUBLISHED')).toBeUndefined();
  });
});
