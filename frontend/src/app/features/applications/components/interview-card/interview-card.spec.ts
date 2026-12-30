import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '@core/auth/auth.service';
import { Role } from '@core/auth/roles';
import { Interview } from '../../models/application.model';
import { InterviewCard } from './interview-card';

const HOUR = 3_600_000;

function buttons(role: Role, interview: Partial<Interview>, startsIn = 24 * HOUR): string {
  TestBed.configureTestingModule({
    providers: [
      provideHttpClient(),
      provideHttpClientTesting(),
      provideRouter([]),
      { provide: AuthService, useValue: { hasRole: (r: Role) => r === role } },
    ],
  });
  const fixture = TestBed.createComponent(InterviewCard);
  fixture.componentRef.setInput('interview', {
    id: 'i1',
    mode: 'VIDEO',
    status: 'CONFIRMED',
    applicationStatus: 'INTERVIEWING',
    meetingLink: 'https://meet.jit.si/secret-room',
    evaluated: false,
    scheduledAt: new Date(Date.now() + startsIn).toISOString(),
    ...interview,
  });
  fixture.detectChanges();
  const page = fixture.nativeElement as HTMLElement;
  expect(page.textContent).not.toContain('meet.jit.si');
  return [...page.querySelectorAll('.actions a, .actions button')].map((b) => b.textContent!.trim()).join(' | ');
}

describe('interview card', () => {
  it('candidate: confirms a planned interview', () => {
    const shown = buttons(Role.CANDIDAT, { status: 'SCHEDULED' });
    expect(shown).toContain('Join the meeting');
    expect(shown).toContain('Confirm');
    expect(shown).not.toContain('Reschedule');
  });

  it('recruiter: "Mark as done" only once the interview has started', () => {
    expect(buttons(Role.RECRUTEUR, {})).not.toContain('Mark as done');
    TestBed.resetTestingModule();
    expect(buttons(Role.RECRUTEUR, {}, -HOUR)).toContain('Mark as done');
  });

  it('recruiter: "Evaluate" or "Show the evaluation", never both, and no meeting link any more', () => {
    const done: Partial<Interview> = { status: 'COMPLETED' };
    expect(buttons(Role.RECRUTEUR, done)).toBe('grade Evaluate');
    TestBed.resetTestingModule();
    expect(buttons(Role.RECRUTEUR, { ...done, evaluated: true })).toBe('visibility Show the evaluation');
  });
});
