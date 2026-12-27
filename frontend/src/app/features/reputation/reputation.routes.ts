import { Routes } from '@angular/router';
import { authGuard } from '@core/auth/auth.guards';
import { ReputationHome } from './pages/reputation-home/reputation-home';

/** MS5 reputation-service: the pages of this feature (all under /reputation). */
export const REPUTATION_ROUTES: Routes = [
  {
    path: '',
    component: ReputationHome,
    canActivate: [authGuard], // any logged-in user
  },
];
