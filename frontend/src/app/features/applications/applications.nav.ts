import { NavSection } from '@core/layout/nav.model';
import { Role } from '@core/auth/roles';

/**
 * MS3 application-service: the links of YOUR section in the top menu.
 * 1 link = a simple link in the menu; 2 links or more = a dropdown named after `title`.
 * Add one line per page. Who sees each link: candidates send applications, recruiters receive them.
 */
export const APPLICATIONS_NAV: NavSection = {
  title: 'Applications',
  items: [
    {
      label: 'Applications',
      icon: 'assignment',
      route: '/applications',
      roles: [Role.CANDIDAT, Role.RECRUTEUR, Role.ADMIN],
    },
  ],
};
