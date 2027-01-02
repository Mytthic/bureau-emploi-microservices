import { initials } from '../components/company-logo/company-logo';
import { contractLabel, publishedText, salaryText } from './job.model';

describe('job offer texts', () => {
  it('writes the salary with its currency', () => {
    expect(salaryText({ salaryMin: 1500, salaryMax: 2500 })).toBe('1,500 – 2,500 TND per month');
    expect(salaryText({ salaryMin: 1500, salaryMax: null })).toBe('From 1,500 TND per month');
    expect(salaryText({ salaryMin: null, salaryMax: 900 })).toBe('Up to 900 TND per month');
    expect(salaryText({ salaryMin: null, salaryMax: null })).toBe('');
  });

  it('keeps the text of an old contract that is not in the list', () => {
    expect(contractLabel('CDI')).not.toBe('');
    expect(contractLabel('blabla')).toBe('blabla');
  });
});

describe('the date of an offer', () => {
  const now = new Date(2027, 0, 2, 9, 0);

  it('counts the days of the calendar', () => {
    expect(publishedText('2027-01-02T01:00:00', now)).toBe('Published today');
    expect(publishedText('2027-01-01T23:30:00', now)).toBe('Published yesterday');
    expect(publishedText('2026-12-31T08:00:00', now)).toBe('Published 2 days ago');
  });

  it('shows the date after one month, and nothing before the publication', () => {
    expect(publishedText('2026-11-05T08:00:00', now)).toBe('Published on Nov 5, 2026');
    expect(publishedText(null, now)).toBe('');
  });
});

describe('the initials of a company', () => {
  it('takes the first two words, or the first two letters', () => {
    expect(initials('Medina Soft')).toBe('MS');
    expect(initials('TechSolutions')).toBe('TS');
    expect(initials('esprit')).toBe('ES');
    expect(initials('Société Générale de Tunis')).toBe('SG');
  });
});
