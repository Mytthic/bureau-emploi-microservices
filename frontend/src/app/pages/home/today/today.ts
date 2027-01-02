import { Component, OnInit, inject, signal } from '@angular/core';
import { formatDate } from '@angular/common';
import { Params } from '@angular/router';
import { Observable, catchError, map, of, shareReplay, switchMap } from 'rxjs';
import { AuthService } from '@core/auth/auth.service';
import { Role } from '@core/auth/roles';
import { Interview, isFinal, isOpenInterview } from '@features/applications/models/application.model';
import { ApplicationsApi } from '@features/applications/services/applications.api';
import { CandidatesApi } from '@features/candidates/services/candidates.api';
import { JobsApi } from '@features/jobs/services/jobs.api';
import { AgentSession } from '@features/reputation/services/agent-session';
import { ReputationApi } from '@features/reputation/services/reputation.api';
import { isOpenSession } from '@features/trainings/models/training.model';
import { TrainingsApi } from '@features/trainings/services/trainings.api';
import { UsersApi } from '@features/users/users.api';
import { NumberCard } from '@shared/ui';

interface Value {
  count?: number | string;
  text: string;
}

interface Card {
  icon: string;
  title: string;
  route: string;
  params?: Params;
  value: Observable<Value>;
}

const day = (iso: string) => formatDate(iso, 'EEE, MMM d', 'en-US');

/**
 * Home page after the login: 4 numbers that tell the user what to do today.
 * Each card asks its own service. If one service is stopped, the other cards still work.
 */
@Component({
  selector: 'app-today',
  imports: [NumberCard],
  template: `
    <div class="card-grid">
      @for (card of cards; track card.title) {
        <app-number-card
          [icon]="card.icon"
          [title]="card.title"
          [route]="card.route"
          [params]="card.params"
          [count]="values()[card.title]?.count"
          [text]="values()[card.title]?.text ?? 'Loading...'"
        />
      }
    </div>
  `,
  styles: `
    .card-grid {
      grid-template-columns: repeat(auto-fit, minmax(min(240px, 100%), 1fr));
      margin-bottom: 40px;
    }
  `,
})
export class Today implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly applications = inject(ApplicationsApi);
  private readonly candidates = inject(CandidatesApi);
  private readonly jobs = inject(JobsApi);
  private readonly trainings = inject(TrainingsApi);
  private readonly reputation = inject(ReputationApi);
  private readonly agent = inject(AgentSession);
  private readonly users = inject(UsersApi);

  protected readonly cards = this.cardsOf(this.auth.roles()[0]);
  protected readonly values = signal<Record<string, Value>>({});

  ngOnInit(): void {
    for (const card of this.cards) {
      card.value
        .pipe(catchError(() => of<Value>({ text: 'Not available right now' })))
        .subscribe((value) => this.values.update((all) => ({ ...all, [card.title]: value })));
    }
  }

  private cardsOf(role: Role | undefined): Card[] {
    switch (role) {
      case Role.CANDIDAT:
        return this.candidateCards();
      case Role.RECRUTEUR:
        return this.recruiterCards();
      case Role.FORMATEUR:
        return this.trainerCards();
      case Role.AGENT_MEDIATION:
        return this.agentCards();
      case Role.ADMIN:
        return this.adminCards();
      default:
        return [];
    }
  }

  private candidateCards(): Card[] {
    return [
      {
        icon: 'send',
        title: 'My applications',
        route: '/applications/mine',
        value: this.applications.mine().pipe(
          map((list) => ({
            count: list.filter((a) => !isFinal(a.status)).length,
            text: list.length ? 'Waiting for an answer' : 'You have not applied to a job yet',
          })),
        ),
      },
      this.interviews(),
      {
        icon: 'badge',
        title: 'My dossier',
        route: '/candidates',
        value: this.candidates.getMyProfileOptional().pipe(
          switchMap((profile) => (profile ? this.candidates.getCompletion() : of(null))),
          map((done) => ({
            count: `${done?.percentage ?? 0}%`,
            text: !done
              ? 'Create it: recruiters read it when you apply'
              : done.complete
                ? 'Your dossier is complete'
                : 'Complete it to get more interviews',
          })),
        ),
      },
      {
        icon: 'school',
        title: 'My trainings',
        route: '/trainings/my-enrollments',
        value: this.trainings.myEnrollments().pipe(
          map((list) => {
            const current = list.filter((e) => e.status === 'REGISTERED' || e.status === 'IN_PROGRESS');
            return {
              count: current.length,
              text: current.length ? 'Registered or in progress' : 'Learn a skill and get a certificate',
            };
          }),
        ),
      },
    ];
  }

  private recruiterCards(): Card[] {
    const received = this.applications.received().pipe(shareReplay(1));
    return [
      {
        icon: 'mark_email_unread',
        title: 'Applications to read',
        route: '/applications/received',
        value: received.pipe(
          map((list) => ({
            count: list.filter((a) => a.status === 'SUBMITTED').length,
            text: 'You have not opened them yet',
          })),
        ),
      },
      {
        icon: 'group',
        title: 'Candidates in progress',
        route: '/applications/received',
        value: received.pipe(
          map((list) => ({
            count: list.filter((a) => a.status !== 'SUBMITTED' && !isFinal(a.status)).length,
            text: 'Waiting for your decision',
          })),
        ),
      },
      this.interviews(),
      {
        icon: 'work',
        title: 'My job offers',
        route: '/jobs/mine',
        value: this.jobs.myRecruiterProfile().pipe(
          map(() => true),
          catchError((error) => {
            if (error.status === 404) return of(false); // no company yet
            throw error;
          }),
          switchMap((hasCompany) => (hasCompany ? this.jobs.mine() : of(null))),
          map((list) => {
            if (!list) return { count: 0, text: 'Tell us about your company first' };
            const count = (status: string) => list.filter((o) => o.status === status).length;
            return {
              count: count('PUBLISHED'),
              text: count('REJECTED')
                ? `Online. ${count('REJECTED')} to correct`
                : count('APPROVED')
                  ? `Online. ${count('APPROVED')} approved, ready to publish`
                  : 'Online: candidates can apply',
            };
          }),
        ),
      },
    ];
  }

  private trainerCards(): Card[] {
    const sessions = this.trainings.mySessions().pipe(
      map((list) => list.filter(isOpenSession).sort((a, b) => a.startDate.localeCompare(b.startDate))),
      shareReplay(1),
    );
    const trainings = this.trainings.myTrainings().pipe(shareReplay(1));
    return [
      {
        icon: 'event',
        title: 'My sessions',
        route: '/trainings/trainer',
        value: sessions.pipe(
          map((open) => {
            const next = open.find((s) => s.status === 'SCHEDULED');
            return {
              count: open.length,
              text: next
                ? `Next: ${next.trainingTitle}, ${day(next.startDate)}`
                : open.length
                  ? 'In progress'
                  : 'No session planned',
            };
          }),
        ),
      },
      {
        icon: 'groups',
        title: 'Candidates enrolled',
        route: '/trainings/trainer',
        value: sessions.pipe(
          map((open) => ({
            count: open.reduce((total, s) => total + s.seatsTaken, 0),
            text: 'In your open sessions',
          })),
        ),
      },
      {
        icon: 'school',
        title: 'Trainings online',
        route: '/trainings/trainer',
        value: trainings.pipe(
          map((list) => ({
            count: list.filter((t) => t.status === 'PUBLISHED').length,
            text: 'Candidates can see them',
          })),
        ),
      },
      {
        icon: 'task_alt',
        title: 'Trainings to publish',
        route: '/trainings/trainer',
        value: trainings.pipe(
          map((list) => {
            const waiting = list.filter((t) => t.status === 'SUBMITTED').length;
            return {
              count: list.filter((t) => t.status === 'APPROVED').length,
              text: waiting ? `${waiting} waiting for the admin` : 'Approved by the admin',
            };
          }),
        ),
      },
    ];
  }

  private agentCards(): Card[] {
    const dashboard = this.agent.load().pipe(
      switchMap((agent) => (agent?.active ? this.reputation.dashboard() : of(null))),
      shareReplay(1),
    );
    const card = (
      icon: string,
      title: string,
      text: string,
      route: string,
      name: 'newComplaintRequests' | 'myOpenComplaints' | 'reviewsToModerate' | 'followUpsToConfirm',
      filter?: string,
    ): Card => ({
      icon,
      title,
      route,
      params: filter ? { filter } : undefined,
      value: dashboard.pipe(
        map((d) => (d ? { count: d[name], text } : { text: 'You need an active agent profile' })),
      ),
    });
    return [
      card('mark_email_unread', 'New complaint requests', 'Nobody has taken them yet', '/reputation/complaint-requests', 'newComplaintRequests', 'SUBMITTED'),
      card('gavel', 'My open complaints', 'Open or in mediation', '/reputation/complaints', 'myOpenComplaints'),
      card('reviews', 'Reviews to check', 'New or contested reviews', '/reputation/review-moderation', 'reviewsToModerate'),
      card('how_to_reg', 'Hires to confirm', 'Check that the person really started', '/reputation/follow-ups', 'followUpsToConfirm', 'PENDING_CONFIRMATION'),
    ];
  }

  private adminCards(): Card[] {
    return [
      {
        icon: 'work',
        title: 'Job offers to check',
        route: '/jobs/review',
        value: this.jobs
          .pendingOffers()
          .pipe(map((list) => ({ count: list.length, text: 'Recruiters wait for your approval' }))),
      },
      {
        icon: 'apartment',
        title: 'Companies to check',
        route: '/jobs/review',
        value: this.jobs
          .pendingRecruiters()
          .pipe(map((list) => ({ count: list.length, text: 'New recruiters wait for you' }))),
      },
      {
        icon: 'school',
        title: 'Trainings to approve',
        route: '/trainings/admin',
        value: this.trainings
          .allTrainings('SUBMITTED')
          .pipe(map((list) => ({ count: list.length, text: 'Trainers wait for your approval' }))),
      },
      {
        icon: 'group',
        title: 'Users',
        route: '/users',
        value: this.users.list({}).pipe(
          map((list) => {
            const blocked = list.filter((u) => !u.enabled).length;
            return { count: list.length, text: blocked ? `${blocked} blocked` : 'All the accounts are active' };
          }),
        ),
      },
    ];
  }

  /** The same card for the candidate and the recruiter. */
  private interviews(): Card {
    return {
      icon: 'event',
      title: 'Next interviews',
      route: '/applications/interviews',
      value: this.applications.myInterviews().pipe(
        map((list) => {
          const now = new Date();
          const next = list.filter((i: Interview) => isOpenInterview(i.status) && new Date(i.scheduledAt) >= now);
          return {
            count: next.length,
            text: next.length
              ? `The next one: ${formatDate(next[0].scheduledAt, 'EEE, MMM d, HH:mm', 'en-US')}`
              : 'No interview planned',
          };
        }),
      ),
    };
  }
}
