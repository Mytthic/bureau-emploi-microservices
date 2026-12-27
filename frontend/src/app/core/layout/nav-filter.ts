import { NavItem, NavSection } from './nav.model';
import { Role } from '@core/auth/roles';

/** Can a user (logged in or not, with these roles) see this link? */
export function canSee(item: NavItem, loggedIn: boolean, roles: Role[]): boolean {
  if (item.public) return true;
  if (!loggedIn) return false;
  if (!item.roles || item.roles.length === 0) return true;
  return item.roles.some((role) => roles.includes(role));
}

/** Keeps only the links the user may see, and drops sections that become empty. */
export function filterNavigation(
  sections: NavSection[],
  loggedIn: boolean,
  roles: Role[],
): NavSection[] {
  return sections
    .map((section) => ({
      ...section,
      items: section.items.filter((item) => canSee(item, loggedIn, roles)),
    }))
    .filter((section) => section.items.length > 0);
}
