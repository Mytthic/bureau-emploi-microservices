import { Routes } from '@angular/router';
import { authGuard } from '@core/auth/auth.guards';
import { Role } from '@core/auth/roles';
import { CandidateDirectory } from './pages/candidate-directory/candidate-directory';
import { CandidateHome } from './pages/candidate-home/candidate-home';
import { CandidateProfileView } from './pages/candidate-profile/candidate-profile';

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
    // the candidate's own dossier, as the recruiters see it
    path: 'preview',
    component: CandidateProfileView,
    canActivate: [authGuard],
    data: { roles: [Role.CANDIDAT] },
    title: 'My dossier',
  },
  {
    path: ':id',
    component: CandidateProfileView,
    canActivate: [authGuard],
    data: { roles: [Role.RECRUTEUR, Role.AGENT_MEDIATION, Role.ADMIN] },
    title: 'Candidate profile',
  },
];
