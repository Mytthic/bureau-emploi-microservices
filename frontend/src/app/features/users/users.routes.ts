import { Routes } from '@angular/router';
import { authGuard } from '@core/auth/auth.guards';
import { Role } from '@core/auth/roles';
import { Profile } from './pages/profile/profile';
import { Users } from './pages/users/users';

/** MS0 user-service: /account/profile and /users. The sign-up page is in app.routes.ts (no menu around it). */
export const ACCOUNT_ROUTES: Routes = [
  { path: 'profile', component: Profile, canActivate: [authGuard], title: 'My profile' },
];

export const USERS_ROUTES: Routes = [
  {
    path: '',
    component: Users,
    canActivate: [authGuard],
    data: { roles: [Role.ADMIN] },
    title: 'Users',
  },
];
