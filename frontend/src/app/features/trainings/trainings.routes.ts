import { Routes } from '@angular/router';
import { authGuard } from '@core/auth/auth.guards';
import { Role } from '@core/auth/roles';
import { TrainingHome } from './pages/training-home/training-home';

/** MS4 training-service: our pages, all under /trainings. */
export const TRAININGS_ROUTES: Routes = [
  { path: '', component: TrainingHome }, // public
  {
    path: 'my-enrollments',
    loadComponent: () =>
      import('./pages/my-enrollments/my-enrollments').then((m) => m.MyEnrollments),
    canActivate: [authGuard],
    data: { roles: [Role.CANDIDAT] },
    title: 'My enrollments',
  },
  {
    path: 'trainer',
    loadComponent: () => import('./pages/trainer-space/trainer-space').then((m) => m.TrainerSpace),
    canActivate: [authGuard],
    data: { roles: [Role.FORMATEUR] },
    title: 'Trainer space',
  },
  {
    path: 'sessions/:id',
    loadComponent: () =>
      import('./pages/session-manage/session-manage').then((m) => m.SessionManage),
    canActivate: [authGuard],
    data: { roles: [Role.FORMATEUR] },
    title: 'Session',
  },
  {
    path: 'admin',
    loadComponent: () =>
      import('./pages/training-admin/training-admin').then((m) => m.TrainingAdmin),
    canActivate: [authGuard],
    data: { roles: [Role.ADMIN] },
    title: 'Trainings to approve',
  },
  {
    // public: an employer without an account scans the QR code of a certificate
    path: 'verify',
    loadComponent: () =>
      import('./pages/verify-certificate/verify-certificate').then((m) => m.VerifyCertificate),
    title: 'Check a certificate',
  },
  // Must stay last: ':id' would also match the words above. Public page.
  {
    path: ':id',
    loadComponent: () =>
      import('./pages/training-detail/training-detail').then((m) => m.TrainingDetail),
    title: 'Training',
  },
];
