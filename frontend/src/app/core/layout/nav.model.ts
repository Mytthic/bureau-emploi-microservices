import { Role } from '@core/auth/roles';

/** One link in the top menu. */
export interface NavItem {
  label: string;
  /** Material Symbols icon name, see https://fonts.google.com/icons */
  icon: string;
  /** Path of the page, e.g. '/jobs'. */
  route: string;
  /**
   * Who sees the link:
   * - `public: true`  -> everyone, even visitors who are not logged in
   * - `roles: [...]`  -> only users with at least one of these roles
   * - both            -> the visitors, and the users with one of these roles
   * - nothing         -> any logged-in user
   */
  public?: boolean;
  roles?: Role[];
}

/**
 * A group of links in the top menu. Each microservice has its own section.
 * 1 link -> shown as a link; 2 links or more -> shown as a dropdown named `title`.
 */
export interface NavSection {
  title: string;
  items: NavItem[];
}
