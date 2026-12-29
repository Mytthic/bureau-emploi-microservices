import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { AuthService } from '@core/auth/auth.service';
import { Role } from '@core/auth/roles';
import { ConfirmService } from '@shared/services/confirm.service';
import { NotificationService } from '@shared/services/notification.service';
import { CandidatesApi } from '../../services/candidates.api';
import { CandidateHome } from './candidate-home';

describe('CandidateHome', () => {
  function setup(roles: Role[]) {
    const authMock = {
      hasRole: (r: Role) => roles.includes(r),
      hasAnyRole: (allowed: readonly Role[]) => allowed.some((r) => roles.includes(r)),
      fullName: signal('Ahmed Ben Ali'),
    };

    const apiMock = {
      getMyProfileOptional: () =>
        of({
          id: 'cand-1',
          keycloakUserId: 'sub-1',
          firstName: 'Ahmed',
          lastName: 'Ben Ali',
          phone: '20123456',
          city: 'Tunis',
          educationLevel: 'Licence',
          status: 'INCOMPLETE' as const,
        }),
      getCompletion: () =>
        of({
          percentage: 50,
          complete: false,
          missing: ['CV', 'Diplôme', "Préférences d'emploi"],
        }),
      listCvs: () => of([]),
      listDiplomas: () => of([]),
      listExperiences: () => of([]),
      listMySkills: () => of([]),
      listSkillCatalogue: () => of([{ id: 's-1', name: 'Java', category: 'Programmation' }]),
      getMyPreferencesOptional: () => of(null),
      listCandidates: () =>
        of([
          {
            id: 'cand-1',
            firstName: 'Ahmed',
            lastName: 'Ben Ali',
            city: 'Tunis',
            educationLevel: 'Licence',
            status: 'INCOMPLETE' as const,
          },
        ]),
    };

    TestBed.configureTestingModule({
      imports: [CandidateHome],
      providers: [
        provideRouter([]),
        { provide: AuthService, useValue: authMock },
        { provide: CandidatesApi, useValue: apiMock },
        { provide: NotificationService, useValue: { success: () => {}, error: () => {}, info: () => {} } },
        { provide: ConfirmService, useValue: { ask: () => of(true) } },
      ],
    });
  }

  it('renders dossier and non-blocking completion bar for CANDIDAT', async () => {
    setup([Role.CANDIDAT]);
    const fixture = TestBed.createComponent(CandidateHome);
    fixture.detectChanges();
    await fixture.whenStable();

    const text = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(text).toContain('My candidate dossier');
    expect(text).toContain('Dossier completion: 50%');
    expect(text).toContain('CV');
  });

  it('renders candidate directory for RECRUTEUR', async () => {
    setup([Role.RECRUTEUR]);
    const fixture = TestBed.createComponent(CandidateHome);
    fixture.detectChanges();
    await fixture.whenStable();

    const text = (fixture.nativeElement as HTMLElement).textContent ?? '';
    expect(text).toContain('Candidate directory');
    expect(text).toContain('Ahmed Ben Ali');
  });
});
