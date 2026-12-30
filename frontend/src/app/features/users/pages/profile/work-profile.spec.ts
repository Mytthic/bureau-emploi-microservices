import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { firstValueFrom, of, throwError } from 'rxjs';
import { Role } from '@core/auth/roles';
import { CandidatesApi } from '@features/candidates/services/candidates.api';
import { JobsApi } from '@features/jobs/services/jobs.api';
import { AgentSession } from '@features/reputation/services/agent-session';
import { TrainingsApi } from '@features/trainings/services/trainings.api';
import { UserAccount } from '../../user.model';
import { WorkProfiles } from './work-profile';

describe('WorkProfiles', () => {
  const account = (role: Role) =>
    ({ firstName: 'Amal', lastName: 'Ben Ali', role }) as UserAccount;
  let sent: unknown[];
  let recruiterAnswer = of({}) as ReturnType<typeof throwError>;

  beforeEach(() => {
    sent = [];
    const keep = (name: string) => (body: unknown) => {
      sent = [name, body];
      return of({});
    };
    TestBed.configureTestingModule({
      providers: [
        { provide: CandidatesApi, useValue: { updateProfile: keep('update') } },
        {
          provide: JobsApi,
          useValue: { myRecruiterProfile: () => recruiterAnswer, saveRecruiterProfile: keep('save') },
        },
        {
          provide: TrainingsApi,
          useValue: { createProfile: keep('create'), updateProfile: keep('update') },
        },
        { provide: AgentSession, useValue: {} },
      ],
    });
  });

  const of_ = (role: Role) => TestBed.inject(WorkProfiles).of(account(role));

  it('has a profile for each role, except the admin', () => {
    expect(of_(Role.CANDIDAT)?.title).toBe('My candidate information');
    expect(of_(Role.RECRUTEUR)?.title).toBe('My company');
    expect(of_(Role.FORMATEUR)?.title).toBe('My trainer profile');
    expect(of_(Role.AGENT_MEDIATION)?.title).toBe('My mediation agent profile');
    expect(of_(Role.ADMIN)).toBeNull();
  });

  it('sends the name of the account, and creates or updates', () => {
    const name = { firstName: 'Amal', lastName: 'Ben Ali' };
    const trainer = of_(Role.FORMATEUR)!;
    trainer.save({ specialty: 'Java' }, false);
    expect(sent).toEqual(['create', { ...name, specialty: 'Java' }]);
    trainer.save({ specialty: 'Java' }, true);
    expect(sent[0]).toBe('update');
  });

  it('clears a text that the candidate emptied', () => {
    of_(Role.CANDIDAT)!.save({ city: 'Tunis' }, true);
    expect(sent[1]).toMatchObject({ phone: '', city: 'Tunis', educationLevel: null });
  });

  it('404 = not created yet, another error stays an error', async () => {
    const recruiter = of_(Role.RECRUTEUR)!;
    recruiterAnswer = throwError(() => new HttpErrorResponse({ status: 404 }));
    expect(await firstValueFrom(recruiter.load())).toBeNull();
    recruiterAnswer = throwError(() => new HttpErrorResponse({ status: 503 }));
    await expect(firstValueFrom(recruiter.load())).rejects.toMatchObject({ status: 503 });
  });
});
