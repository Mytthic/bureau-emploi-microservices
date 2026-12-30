import { Routes } from '@angular/router';
import { authGuard } from '@core/auth/auth.guards';
import { Role } from '@core/auth/roles';
import { JobDetail } from './pages/job-detail/job-detail';
import { JobForm } from './pages/job-form/job-form';
import { JobList } from './pages/job-list/job-list';
import { JobReview } from './pages/job-review/job-review';
import { MyJobs } from './pages/my-jobs/my-jobs';

const RECRUITER = { canActivate: [authGuard], data: { roles: [Role.RECRUTEUR] } };

/** MS2 job-service: the pages of this feature, all under /jobs (see app.routes.ts). */
export const JOBS_ROUTES: Routes = [
  { path: '', component: JobList, title: 'Job offers' }, // public
  { path: 'mine', component: MyJobs, ...RECRUITER, title: 'My job offers' },
  { path: 'new', component: JobForm, ...RECRUITER, title: 'New job offer' },
  {
    path: 'review',
    component: JobReview,
    canActivate: [authGuard],
    data: { roles: [Role.ADMIN] },
    title: 'Offers to review',
  },
  { path: ':id/edit', component: JobForm, ...RECRUITER, title: 'Edit a job offer' },
  // keep ':id' LAST: otherwise 'mine' or 'new' would be read as an id
  { path: ':id', component: JobDetail, title: 'Job offer' }, // public
];
