import { contractLabel, salaryText } from './job.model';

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
