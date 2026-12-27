import { NavSection } from '@core/layout/nav.model';

/**
 * MS1 candidate-service: the links of YOUR section in the top menu.
 * 1 link = a simple link in the menu; 2 links or more = a dropdown named after `title`.
 * Add one line per page. Who sees each link: any logged-in user (a candidate sees their profile, a recruiter searches).
 */
export const CANDIDATES_NAV: NavSection = {
  title: 'Candidates',
  items: [{ label: 'Candidates', icon: 'badge', route: '/candidates' }],
};
