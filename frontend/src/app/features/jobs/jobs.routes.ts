import { Routes } from '@angular/router';
import { JobHome } from './pages/job-home/job-home';

/**
 * MS2 job-service: the pages of this feature.
 * They are all under /jobs (see app.routes.ts), so `path: 'new'` means /jobs/new.
 */
export const JOBS_ROUTES: Routes = [
  {
    path: '',
    component: JobHome,
    // Public page: no guard. Add `canActivate: [authGuard]` on pages that need a login.
  },
  // Add your pages here, for example:
  // { path: ':id', component: MyDetailPage, canActivate: [authGuard], data: { roles: [Role.ADMIN] } },
];
