import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { MyApplications } from './my-applications/my-applications';

const GATEWAY = 'http://localhost:8080';
const OFFER = 'bb7b72ae-b1fd-46da-825b-9101a0e7604a';
const UNKNOWN = '11111111-1111-1111-1111-111111111111';

describe('the applications show the title of the offer, not its id', () => {
  it('my applications: title and company, or "Title not available"', () => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    const http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(MyApplications);
    fixture.detectChanges();

    const application = { status: 'SUBMITTED', appliedAt: '2026-12-29T14:57:57', warned: false };
    http.expectOne(GATEWAY + '/api/applications/me').flush([
      { ...application, id: 'a1', jobOfferId: OFFER },
      { ...application, id: 'a2', jobOfferId: UNKNOWN },
    ]);
    http
      .expectOne(
        (r) =>
          r.url === GATEWAY + '/api/jobs/summaries' &&
          r.params.get('ids') === `${OFFER},${UNKNOWN}`,
      )
      .flush([{ id: OFFER, title: 'Java developer', companyName: 'TechSolutions' }]);
    fixture.detectChanges();

    const text = (fixture.nativeElement as HTMLElement).textContent!;
    expect(text).toContain('Java developer');
    expect(text).toContain('TechSolutions');
    expect(text).toContain('Title not available');
    expect(text).not.toContain(OFFER.slice(0, 8));
    expect(text).not.toContain(UNKNOWN.slice(0, 8));
  });
});
