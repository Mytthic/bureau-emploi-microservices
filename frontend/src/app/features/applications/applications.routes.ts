import { Routes } from '@angular/router';
import { authGuard } from '@core/auth/auth.guards';
import { Role } from '@core/auth/roles';
import { ApplicationHome } from './pages/application-home/application-home';
import { MyApplications } from './pages/my-applications/my-applications';
import { ApplicationDetail } from './pages/application-detail/application-detail';
import { AllApplications } from './pages/all-applications/all-applications';
import { JobApplications } from './pages/job-applications/job-applications';

/**
 * MS3 application-service: the pages of this feature.
 * They are all under /applications (see app.routes.ts), so `path: 'mine'` means /applications/mine.
 * The real security is in the gateway and in application-service: these roles only hide pages.
 */
export const APPLICATIONS_ROUTES: Routes = [
  {
    path: '',
    component: ApplicationHome,
    canActivate: [authGuard],
    data: { roles: [Role.CANDIDAT, Role.RECRUTEUR, Role.ADMIN] },
  },
  {
    path: 'mine',
    component: MyApplications,
    canActivate: [authGuard],
    data: { roles: [Role.CANDIDAT] },
    title: 'My applications',
  },
  {
    path: 'job',
    component: JobApplications,
    canActivate: [authGuard],
    data: { roles: [Role.RECRUTEUR, Role.ADMIN] },
    title: 'Applications to my job offer',
  },
  {
    path: 'all',
    component: AllApplications,
    canActivate: [authGuard],
    data: { roles: [Role.ADMIN] },
    title: 'All applications',
  },
  // keep ':id' LAST: otherwise 'mine', 'job' or 'all' would be read as an id
  {
    path: ':id',
    component: ApplicationDetail,
    canActivate: [authGuard],
    data: { roles: [Role.CANDIDAT, Role.RECRUTEUR, Role.ADMIN] },
    title: 'Application',
  },
];
