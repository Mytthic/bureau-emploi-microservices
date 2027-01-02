import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { AuthService } from '@core/auth/auth.service';
import { ROLE_LABELS, Role } from '@core/auth/roles';
import { environment } from '@env';
import { LatestOffers } from '@features/jobs/components/latest-offers/latest-offers';
import { JobOffer } from '@features/jobs/models/job.model';
import { JobsApi } from '@features/jobs/services/jobs.api';
import { TrainingsApi } from '@features/trainings/services/trainings.api';
import { Today } from './today/today';

/** The sentence under "Welcome back": what this user does here. */
const WELCOME: Record<Role, string> = {
  [Role.CANDIDAT]: 'Find your next job, follow your applications and learn new skills.',
  [Role.RECRUTEUR]: 'Publish your job offers and find the right candidates for your company.',
  [Role.FORMATEUR]: 'Plan your sessions, follow your candidates and deliver their certificates.',
  [Role.AGENT_MEDIATION]: 'Follow the candidates in their new job and help them solve their problems.',
  [Role.ADMIN]: 'Manage the accounts and check what is published on the platform.',
};

/** What a visitor can do here. */
const STEPS = [
  { icon: 'person_add', title: 'Create your account', text: 'Candidate, recruiter or trainer: it is free and takes one minute.' },
  { icon: 'send', title: 'Apply or recruit', text: 'Send your CV to verified companies, or publish your job offers.' },
  { icon: 'workspace_premium', title: 'Learn and grow', text: 'Follow a training and earn a certificate that employers can check.' },
];

/** The main button of each role, in the banner. */
const ACTIONS: Record<Role, { label: string; icon: string; route: string }> = {
  [Role.CANDIDAT]: { label: 'Find a job', icon: 'search', route: '/jobs' },
  [Role.RECRUTEUR]: { label: 'My job offers', icon: 'work_history', route: '/jobs/mine' },
  [Role.FORMATEUR]: { label: 'Trainer space', icon: 'co_present', route: '/trainings/trainer' },
  [Role.AGENT_MEDIATION]: { label: 'My dashboard', icon: 'handshake', route: '/reputation' },
  [Role.ADMIN]: { label: 'Offers to review', icon: 'fact_check', route: '/jobs/review' },
};

/**
 * Home page.
 *   - a visitor: search a job, the latest offers and how the platform works
 *   - a user: what matters today (see Today). A candidate also sees the latest offers.
 */
@Component({
  selector: 'app-home',
  imports: [RouterLink, MatButtonModule, MatIconModule, LatestOffers, Today],
  templateUrl: './home.html',
  styleUrl: './home.scss',
})
export class Home implements OnInit {
  private readonly jobs = inject(JobsApi);
  private readonly trainings = inject(TrainingsApi);
  private readonly router = inject(Router);
  protected readonly auth = inject(AuthService);
  protected readonly appName = environment.appName;
  protected readonly roleLabels = ROLE_LABELS;
  protected readonly steps = STEPS;

  protected readonly offers = signal<JobOffer[]>([]);
  private readonly trainingCount = signal(0);

  protected readonly welcome = computed(() => WELCOME[this.auth.roles()[0]] ?? '');
  protected readonly action = computed(() => ACTIONS[this.auth.roles()[0]]);

  /** The numbers under the search bar. A zero is not shown. */
  protected readonly numbers = computed(() =>
    [
      { value: this.offers().length, one: 'job offer', many: 'job offers' },
      {
        value: new Set(this.offers().map((o) => o.recruiterId)).size,
        one: 'company recruiting',
        many: 'companies recruiting',
      },
      { value: this.trainingCount(), one: 'training', many: 'trainings' },
    ].filter((n) => n.value > 0),
  );

  ngOnInit(): void {
    const visitor = !this.auth.isLoggedIn();
    // If a service is stopped, this part is not shown and the page still opens.
    if (visitor || this.auth.hasRole(Role.CANDIDAT)) {
      this.jobs.list().subscribe({ next: (list) => this.offers.set(list), error: () => {} });
    }
    if (visitor) {
      this.trainings
        .catalogue()
        .subscribe({ next: (list) => this.trainingCount.set(list.length), error: () => {} });
    }
  }

  protected search(words: string): void {
    void this.router.navigate(['/jobs'], { queryParams: { q: words.trim() || null } });
  }
}
