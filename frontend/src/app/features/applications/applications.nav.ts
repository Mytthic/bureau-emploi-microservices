import { NavSection } from '@core/layout/nav.model';
import { Role } from '@core/auth/roles';

/**
 * MS3 application-service: the links of YOUR section in the top menu.
 * 1 link = a simple link in the menu; 2 links or more = a dropdown named after `title`.
 */
export const APPLICATIONS_NAV: NavSection = {
  title: 'Applications',
  items: [
    {
      label: 'Find a job',
      icon: 'travel_explore',
      route: '/applications/jobs',
      roles: [Role.CANDIDAT],
    },
    {
      label: 'My applications',
      icon: 'assignment_ind',
      route: '/applications/mine',
      roles: [Role.CANDIDAT],
    },
    {
      label: 'Received applications',
      icon: 'work',
      route: '/applications/received',
      roles: [Role.RECRUTEUR],
    },
    {
      label: 'All applications',
      icon: 'admin_panel_settings',
      route: '/applications/all',
      roles: [Role.ADMIN],
    },
  ],
};
