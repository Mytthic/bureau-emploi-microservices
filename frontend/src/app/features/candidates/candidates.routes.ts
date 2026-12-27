import { Routes } from '@angular/router';
import { authGuard } from '@core/auth/auth.guards';
import { CandidateHome } from './pages/candidate-home/candidate-home';

/**
 * MS1 candidate-service: the pages of this feature.
 * They are all under /candidates (see app.routes.ts), so `path: 'new'` means /candidates/new.
 */
export const CANDIDATES_ROUTES: Routes = [
  {
    path: '',
    component: CandidateHome,
    canActivate: [authGuard], // any logged-in user
  },
  // Add your pages here, for example:
  // { path: ':id', component: MyDetailPage, canActivate: [authGuard], data: { roles: [Role.ADMIN] } },
];
