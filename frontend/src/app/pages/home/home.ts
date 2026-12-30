import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { AuthService } from '@core/auth/auth.service';
import { ROLE_LABELS, Role } from '@core/auth/roles';
import { NAVIGATION } from '@core/layout/navigation';
import { filterNavigation } from '@core/layout/nav-filter';
import { environment } from '@env';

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

/** Landing page: welcome text and shortcuts for the user's role. */
@Component({
  selector: 'app-home',
  imports: [RouterLink, MatCardModule, MatButtonModule, MatIconModule],
  templateUrl: './home.html',
  styleUrl: './home.scss',
})
export class Home {
  protected readonly auth = inject(AuthService);
  protected readonly appName = environment.appName;
  protected readonly roleLabels = ROLE_LABELS;

  protected readonly steps = STEPS;
  protected readonly welcome = computed(() => {
    const role = this.auth.roles()[0];
    return role ? WELCOME[role] : '';
  });

  /** The same links as the top menu (without "Home"), shown as cards. */
  protected readonly shortcuts = computed(() =>
    filterNavigation(NAVIGATION, this.auth.isLoggedIn(), this.auth.roles())
      .filter((section) => section.title !== 'General')
      .flatMap((section) => section.items),
  );
}
