import { Role } from '@core/auth/roles';
import { NavSection } from '@core/layout/nav.model';

/** MS0 user-service. "My profile" is in the user menu, at the right of the header. */
export const USERS_NAV: NavSection = {
  title: 'Users',
  items: [{ label: 'Users', icon: 'group', route: '/users', roles: [Role.ADMIN] }],
};
