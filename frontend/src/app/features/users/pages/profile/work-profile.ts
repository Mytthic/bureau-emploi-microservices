import { HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, map, of, throwError } from 'rxjs';
import { Role } from '@core/auth/roles';
import {
  EDUCATION_LEVELS,
  PHONE_MESSAGE,
  PHONE_PATTERN,
} from '@features/candidates/models/candidate.model';
import { CandidatesApi } from '@features/candidates/services/candidates.api';
import { RecruiterRequest } from '@features/jobs/models/job.model';
import { JobsApi } from '@features/jobs/services/jobs.api';
import { AgentSession } from '@features/reputation/services/agent-session';
import { ReputationApi } from '@features/reputation/services/reputation.api';
import { FormField } from '@features/reputation/ui';
import { TrainerRequest } from '@features/trainings/models/training.model';
import { TrainingsApi } from '@features/trainings/services/trainings.api';
import { UserAccount } from '../../user.model';

type Values = Record<string, unknown>;

/**
 * The part of the profile that belongs to the work of the user. Each role has its own microservice:
 * candidate = MS1, recruiter = MS2, trainer = MS4, mediation agent = MS5. The admin has none.
 */
export interface WorkProfile {
  title: string;
  /** Shown while the profile does not exist yet. */
  why: string;
  fields: FormField[];
  /** null = not created yet. */
  load: () => Observable<Values | null>;
  save: (values: Values, exists: boolean) => Observable<unknown>;
  /** A page with more to fill in. */
  more?: { label: string; route: string };
}

const text = (key: string, label: string, maxLength: number, required = true): FormField => ({
  key,
  label,
  type: 'text',
  maxLength,
  required,
});

const CHECKED_AGAIN = 'After a change, an administrator checks your company again';

@Injectable({ providedIn: 'root' })
export class WorkProfiles {
  private readonly candidates = inject(CandidatesApi);
  private readonly jobs = inject(JobsApi);
  private readonly trainings = inject(TrainingsApi);
  private readonly reputation = inject(ReputationApi);
  private readonly agentSession = inject(AgentSession);

  /** The name is not asked again: it is the one of the account. */
  of(account: UserAccount): WorkProfile | null {
    const name = { firstName: account.firstName, lastName: account.lastName };

    switch (account.role) {
      case Role.CANDIDAT:
        return {
          title: 'My candidate information',
          why: 'Recruiters need it to know you. You also need it to apply for a job.',
          fields: [
            {
              ...text('phone', 'Phone', 30, false),
              pattern: { regex: PHONE_PATTERN, message: PHONE_MESSAGE },
            },
            text('city', 'City', 100, false),
            {
              key: 'educationLevel',
              label: 'Education level',
              type: 'select',
              options: EDUCATION_LEVELS.map((level) => ({ value: level, label: level })),
            },
          ],
          load: () => this.candidates.getMyProfileOptional().pipe(map(asValues)),
          save: (v, exists) => {
            const body = {
              ...name,
              phone: String(v['phone'] ?? ''),
              city: String(v['city'] ?? ''),
              // null = not chosen: the server keeps what it has
              educationLevel: v['educationLevel'] ? String(v['educationLevel']) : null,
            };
            return exists ? this.candidates.updateProfile(body) : this.candidates.createProfile(body);
          },
          more: { label: 'Open my dossier (CV, skills, diplomas)', route: '/candidates' },
        };

      case Role.RECRUTEUR:
        return {
          title: 'My company',
          why: 'An administrator checks your company before you can publish job offers.',
          fields: [
            { ...text('companyName', 'Company name', 150), hint: CHECKED_AGAIN },
            { ...text('registrationNumber', 'Registration number', 50), hint: CHECKED_AGAIN },
            text('companySector', 'Company sector', 100),
            text('address', 'Address', 255),
          ],
          load: () => orNull(this.jobs.myRecruiterProfile()),
          save: (v) => this.jobs.saveRecruiterProfile({ ...v, ...name } as RecruiterRequest),
          more: { label: 'Open my job offers', route: '/jobs/mine' },
        };

      case Role.FORMATEUR:
        return {
          title: 'My trainer profile',
          why: 'You need it before you can create a training.',
          fields: [
            text('specialty', 'Specialty', 150),
            text('qualification', 'Qualification (optional)', 255, false),
          ],
          load: () => orNull(this.trainings.myProfile()),
          save: (v, exists) => {
            const body = { ...v, ...name } as TrainerRequest;
            return exists ? this.trainings.updateProfile(body) : this.trainings.createProfile(body);
          },
          more: { label: 'Open my trainings', route: '/trainings/trainer' },
        };

      case Role.AGENT_MEDIATION:
        return {
          title: 'My mediation agent profile',
          why: 'You need it before you can work on reviews and complaints.',
          fields: [text('specialty', 'Specialty (optional)', 150, false)],
          load: () => this.agentSession.load().pipe(map(asValues)),
          save: (v, exists) => this.agentSession.save({ ...v, ...name }, exists),
          more: { label: 'Open reviews and mediation', route: '/reputation' },
        };

      default:
        return null;
    }
  }
}

const asValues = (profile: object | null) => profile as Values | null;

/** 404 = the profile does not exist yet. */
const orNull = (request: Observable<object>): Observable<Values | null> =>
  request.pipe(
    map(asValues),
    catchError((error: HttpErrorResponse) =>
      error.status === 404 ? of(null) : throwError(() => error),
    ),
  );
