import { Routes } from '@angular/router';
import { authGuard } from '@core/auth/auth.guards';
import { Role } from '@core/auth/roles';
import { ApplicationHome } from './pages/application-home/application-home';

/**
 * MS3 application-service: the pages of this feature.
 * They are all under /applications (see app.routes.ts), so `path: 'new'` means /applications/new.
 */
export const APPLICATIONS_ROUTES: Routes = [
  {
    path: '',
    component: ApplicationHome,
    canActivate: [authGuard],
    data: { roles: [Role.CANDIDAT, Role.RECRUTEUR, Role.ADMIN] },
  },
  // Add your pages here, for example:
  // { path: ':id', component: MyDetailPage, canActivate: [authGuard], data: { roles: [Role.ADMIN] } },
];
