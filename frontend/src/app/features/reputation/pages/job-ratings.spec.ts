import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { followUpStatus } from '../models/follow-up.model';
import { CompanyRatingLink } from '../ui';

describe('the rating of a company on its job offers', () => {
  const COMPANY = '3f2b8c1e-1234-4abc-9def-0123456789ab';

  function open() {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    const fixture = TestBed.createComponent(CompanyRatingLink);
    fixture.componentRef.setInput('companyId', COMPANY);
    fixture.detectChanges();
    const call = TestBed.inject(HttpTestingController).expectOne(
      'http://localhost:8080/api/reviews/ratings',
    );
    return { call, fixture, page: fixture.nativeElement as HTMLElement };
  }

  it('shows the average and opens the reviews of this company', () => {
    const { call, fixture, page } = open();
    call.flush([{ recruiterId: COMPANY, average: 4.25, reviews: 2 }]);
    fixture.detectChanges();
    expect(page.textContent).toContain('4.3');
    expect(page.textContent).toContain('2 reviews');
    expect(page.querySelector('a')!.getAttribute('href')).toBe(
      `/reputation/company-reviews?company=${COMPANY}`,
    );
  });

  it('shows nothing without reviews, or when the service is stopped', () => {
    const { call, fixture, page } = open();
    call.flush('', { status: 503, statusText: 'Service Unavailable' });
    fixture.detectChanges();
    expect(page.textContent!.trim()).toBe('');
  });
});

describe('the status of a follow-up', () => {
  it('says when the person never started', () => {
    expect(followUpStatus({ status: 'CLOSED', hireConfirmedAt: null })).toBe('DID_NOT_START');
    expect(followUpStatus({ status: 'CLOSED', hireConfirmedAt: '2026-12-01T10:00:00' })).toBe(
      'CLOSED',
    );
  });
});
