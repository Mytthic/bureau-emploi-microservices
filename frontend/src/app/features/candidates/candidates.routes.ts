import { Routes } from '@angular/router';
import { authGuard } from '@core/auth/auth.guards';
import { Role } from '@core/auth/roles';
import { CandidateDirectory } from './pages/candidate-directory/candidate-directory';
import { CandidateHome } from './pages/candidate-home/candidate-home';
import { CandidateProfileView } from './pages/candidate-profile/candidate-profile';
import { SkillsCatalogue } from './pages/skills-catalogue/skills-catalogue';

/**
 * MS1 candidate-service: pages under /candidates.
 */
export const CANDIDATES_ROUTES: Routes = [
  {
    path: '',
    component: CandidateHome,
    canActivate: [authGuard],
    title: 'Candidates',
  },
  {
    path: 'directory',
    component: CandidateDirectory,
    canActivate: [authGuard],
    data: { roles: [Role.RECRUTEUR, Role.AGENT_MEDIATION, Role.ADMIN] },
    title: 'Candidate directory',
  },
  {
    path: 'skills',
    component: SkillsCatalogue,
    title: 'Skills catalogue',
  },
  {
    path: ':id',
    component: CandidateProfileView,
    canActivate: [authGuard],
    data: { roles: [Role.RECRUTEUR, Role.AGENT_MEDIATION, Role.ADMIN] },
    title: 'Candidate profile',
  },
];
