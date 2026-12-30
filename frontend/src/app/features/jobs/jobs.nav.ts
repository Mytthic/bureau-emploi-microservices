import { Role } from '@core/auth/roles';
import { NavSection } from '@core/layout/nav.model';

/**
 * MS2 job-service: the links of YOUR section in the top menu.
 * 1 link = a simple link in the menu; 2 links or more = a dropdown named after `title`.
 * Add one line per page. Who sees each link: public: GET /api/jobs/** is open to visitors in the gateway.
 */
export const JOBS_NAV: NavSection = {
  title: 'Job offers',
  items: [
    { label: 'Job offers', icon: 'work', route: '/jobs', public: true },
    { label: 'My job offers', icon: 'work_history', route: '/jobs/mine', roles: [Role.RECRUTEUR] },
    { label: 'Offers to review', icon: 'fact_check', route: '/jobs/review', roles: [Role.ADMIN] },
  ],
};
