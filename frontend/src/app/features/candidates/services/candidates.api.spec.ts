import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '@env';
import { CandidatesApi } from './candidates.api';

describe('CandidatesApi', () => {
  let api: CandidatesApi;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    api = TestBed.inject(CandidatesApi);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('returns null when getMyProfileOptional receives 404', () => {
    let result: unknown = 'initial';
    api.getMyProfileOptional().subscribe((res) => {
      result = res;
    });

    const req = httpMock.expectOne(`${environment.apiUrl}/api/candidates/me`);
    expect(req.request.method).toBe('GET');
    req.flush({ detail: 'Not found' }, { status: 404, statusText: 'Not Found' });

    expect(result).toBeNull();
  });

  it('uploads CV as multipart FormData through gateway', () => {
    const file = new File(['hello'], 'cv-java.pdf', { type: 'application/pdf' });
    let uploadedName = '';

    api.uploadCv(file).subscribe((res) => {
      uploadedName = res.fileName;
    });

    const req = httpMock.expectOne(`${environment.apiUrl}/api/candidates/me/cvs`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body instanceof FormData).toBe(true);
    req.flush({
      id: 'cv-1',
      fileName: 'cv-java.pdf',
      isPrimary: true,
      uploadedAt: '2026-12-28T10:00:00',
    });

    expect(uploadedName).toBe('cv-java.pdf');
  });

  it('lists skill catalogue via GET /api/skills', () => {
    let names: string[] = [];
    api.listSkillCatalogue().subscribe((skills) => {
      names = skills.map((s) => s.name);
    });

    const req = httpMock.expectOne(`${environment.apiUrl}/api/skills`);
    expect(req.request.method).toBe('GET');
    req.flush([{ id: 's-1', name: 'Java', category: 'Programmation' }]);

    expect(names).toEqual(['Java']);
  });
});
