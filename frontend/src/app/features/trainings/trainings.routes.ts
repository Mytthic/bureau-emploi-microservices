import { Routes } from '@angular/router';
import { TrainingHome } from './pages/training-home/training-home';

/**
 * MS4 training-service: the pages of this feature.
 * They are all under /trainings (see app.routes.ts), so `path: 'new'` means /trainings/new.
 */
export const TRAININGS_ROUTES: Routes = [
  {
    path: '',
    component: TrainingHome,
    // Public page: no guard. Add `canActivate: [authGuard]` on pages that need a login.
  },
  // Add your pages here, for example:
  // { path: ':id', component: MyDetailPage, canActivate: [authGuard], data: { roles: [Role.ADMIN] } },
];
