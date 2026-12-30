import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Type } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '@core/auth/auth.service';
import { CompanyReviews } from './company-reviews/company-reviews';
import { FollowUps } from './follow-ups/follow-ups';

const GATEWAY = 'http://localhost:8080';
const SARAH = '3f2b8c1e-1234-4abc-9def-0123456789ab';
const AHMED = '7c045f26-1234-4abc-9def-0123456789ab';
const TECH_SOLUTIONS = {
  recruiterId: SARAH,
  companyName: 'TechSolutions',
  companySector: 'IT',
};

describe('the pages show names, not ids', () => {
  let http: HttpTestingController;

  function open<T>(page: Type<T>, role: string) {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        {
          provide: AuthService,
          useValue: { hasRole: (r: string) => r === role, userId: () => SARAH },
        },
      ],
    });
    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(page);
    fixture.detectChanges();
    return {
      text: () => (fixture.nativeElement as HTMLElement).textContent!,
      answer(path: string, body: object[]) {
        http.expectOne(GATEWAY + path).flush(body);
        fixture.detectChanges();
      },
    };
  }

  it('follow-ups: name of the company and readable dates in the notes', () => {
    const page = open(FollowUps, 'AGENT_MEDIATION');
    page.answer('/api/follow-ups', [
      {
        id: 'f1',
        candidateId: 'c1',
        recruiterId: SARAH,
        status: 'ACTIVE',
        createdAt: '2026-12-07T10:00:00',
        notes: '[2026-12-07T20:04:44] Started on Monday',
      },
    ]);
    page.answer('/api/recruiters/companies', [TECH_SOLUTIONS]);
    expect(page.text()).toContain('Company: TechSolutions');
    expect(page.text()).toContain('Dec 7, 2026, 8:04 PM: Started on Monday');
    expect(page.text()).not.toContain(SARAH.slice(0, 8));
  });

  it('follow-ups: names of the candidates, asked in one call', async () => {
    const page = open(FollowUps, 'AGENT_MEDIATION');
    const item = { recruiterId: SARAH, status: 'ACTIVE', createdAt: '2026-12-07T10:00:00' };
    page.answer('/api/follow-ups', [
      { ...item, id: 'f1', candidateId: AHMED },
      { ...item, id: 'f2', candidateId: 'without-dossier' },
      { ...item, id: 'f3', candidateId: AHMED },
    ]);
    page.answer('/api/recruiters/companies', [TECH_SOLUTIONS]);
    await new Promise((resolve) => setTimeout(resolve));
    page.answer(`/api/candidates/names?ids=${AHMED},without-dossier`, [
      { userId: AHMED, fullName: 'Ahmed Ben Ali', city: 'Tunis' },
    ]);
    expect(page.text().match(/Ahmed Ben Ali/g)).toHaveLength(2);
    expect(page.text()).toContain('Name not available');
    expect(page.text()).not.toContain('without-dossier');
    await new Promise((resolve) => setTimeout(resolve));
    http.verify(); // a name that does not exist is not asked again and again
  });

  it('company reviews: a recruiter sees the name of their company', () => {
    const page = open(CompanyReviews, 'RECRUTEUR');
    page.answer(`/api/reviews/company/${SARAH}`, []);
    page.answer('/api/recruiters/companies', [TECH_SOLUTIONS]);
    expect(page.text()).toContain('TechSolutions');
    expect(page.text()).not.toContain('cannot find your company');
  });

  it('company reviews: a visitor sees all the companies, the best rated first', () => {
    const page = open(CompanyReviews, '');
    page.answer('/api/recruiters/companies', [
      { recruiterId: AHMED, companyName: 'Atlas', companySector: 'Food' },
      TECH_SOLUTIONS,
    ]);
    page.answer('/api/reviews/ratings', [{ recruiterId: SARAH, average: 4, reviews: 2 }]);
    expect(page.text()).toContain('2 reviews');
    expect(page.text()).toContain('No reviews yet');
    expect(page.text().indexOf('TechSolutions')).toBeLessThan(page.text().indexOf('Atlas'));
  });

  it('company reviews: a recruiter without a verified company is told what to do', () => {
    const page = open(CompanyReviews, 'RECRUTEUR');
    page.answer(`/api/reviews/company/${SARAH}`, []);
    page.answer('/api/recruiters/companies', []);
    expect(page.text()).toContain('Candidates cannot find your company yet');
    expect(page.text()).not.toContain(SARAH.slice(0, 8));
  });
});
