import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ReputationApi } from './reputation.api';

describe('ReputationApi', () => {
  const gateway = 'http://localhost:8080';
  let api: ReputationApi;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    api = TestBed.inject(ReputationApi);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('publishes a review with the body that ReviewModerationRequest expects', () => {
    api.moderateReview('r1', { decision: 'APPROVE', authorVerified: true }).subscribe();
    const call = http.expectOne(`${gateway}/api/reviews/r1/moderate`);
    expect(call.request.method).toBe('POST');
    expect(call.request.body).toEqual({ decision: 'APPROVE', authorVerified: true });
    call.flush({});
  });

  it('filters the complaints only when a status is given', () => {
    api.complaints().subscribe();
    http.expectOne(`${gateway}/api/complaints`).flush([]);
    api.complaints('OPEN').subscribe();
    http.expectOne(`${gateway}/api/complaints?status=OPEN`).flush([]);
  });

  it('activates an agent with PATCH', () => {
    api.setAgentActive('a1', false).subscribe();
    const call = http.expectOne(`${gateway}/api/agents/a1/active`);
    expect(call.request.method).toBe('PATCH');
    expect(call.request.body).toEqual({ active: false });
    call.flush({});
  });
});
