import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { AuthService } from '@core/auth/auth.service';
import { Role } from '@core/auth/roles';
import { Home } from './home';

const GATEWAY = 'http://localhost:8080';

function open(role: Role | null) {
  const auth = {
    isLoggedIn: signal(!!role),
    roles: signal(role ? [role] : []),
    fullName: signal('Ahmed Candidat'),
    userId: signal('u1'),
    hasRole: (r: Role) => r === role,
  };
  TestBed.configureTestingModule({
    providers: [
      provideHttpClient(),
      provideHttpClientTesting(),
      provideRouter([]),
      { provide: AuthService, useValue: auth },
    ],
  });
  const fixture = TestBed.createComponent(Home);
  fixture.detectChanges();
  return { fixture, http: TestBed.inject(HttpTestingController), page: fixture.nativeElement as HTMLElement };
}

const offer = (id: string, publishedAt: string) => ({
  id, title: 'Offer ' + id, companyName: 'Medina Soft', recruiterId: 'r1', location: 'Tunis',
  contractType: 'CDI', salaryMin: null, salaryMax: null, publishedAt,
});

describe('home page', () => {
  it('visitor: the numbers, the 3 newest offers and the search', () => {
    const { fixture, http, page } = open(null);
    http.expectOne(GATEWAY + '/api/jobs').flush([
      offer('A', '2026-12-01T10:00:00'), offer('B', '2026-12-04T10:00:00'),
      offer('C', '2026-12-03T10:00:00'), offer('D', '2026-12-02T10:00:00'),
    ]);
    http.expectOne(GATEWAY + '/api/trainings').flush([]);
    fixture.detectChanges();

    expect(page.querySelector('.numbers')!.textContent).toContain('4 job offers');
    expect(page.querySelector('.numbers')!.textContent).toContain('1 company recruiting');
    expect(page.querySelector('.numbers')!.textContent).not.toContain('training');
    expect([...page.querySelectorAll('.offers h3')].map((t) => t.textContent)).toEqual(['Offer B', 'Offer C', 'Offer D']);

    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    page.querySelector('input')!.value = ' java tunis ';
    page.querySelector('form')!.dispatchEvent(new Event('submit'));
    expect(navigate).toHaveBeenCalledWith(['/jobs'], { queryParams: { q: 'java tunis' } });
  });

  it('candidate: counts what is open, and one stopped service does not break the page', () => {
    const { fixture, http, page } = open(Role.CANDIDAT);
    http.expectOne(GATEWAY + '/api/applications/me').flush([{ status: 'SUBMITTED' }, { status: 'REJECTED' }]);
    http.expectOne(GATEWAY + '/api/interviews/me').flush('', { status: 503, statusText: 'Stopped' });
    http.expectOne(GATEWAY + '/api/candidates/me').flush('', { status: 404, statusText: 'Not found' });
    http.expectOne(GATEWAY + '/api/enrollments/me').flush([]);
    http.expectOne(GATEWAY + '/api/jobs').flush([]);
    fixture.detectChanges();

    const cards = [...page.querySelectorAll('app-number-card')].map((c) => [...c.querySelectorAll('.count, h2, p')].map((e) => e.textContent).join(' '));
    expect(cards[0]).toContain('1 My applications');
    expect(cards[1]).toContain('Not available right now');
    expect(cards[2]).toContain('0% My dossier Create it');
    expect(cards[3]).toContain('0 My trainings');
  });
});
