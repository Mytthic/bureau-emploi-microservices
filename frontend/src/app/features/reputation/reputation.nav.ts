import { NavSection } from '@core/layout/nav.model';

/**
 * MS5 reputation-service: the links of this section in the top menu.
 * Any logged-in user sees "Reviews & mediation"; the page itself shows different
 * content for candidates and for mediation agents.
 */
export const REPUTATION_NAV: NavSection = {
  title: 'Reputation',
  items: [{ label: 'Reviews & mediation', icon: 'reviews', route: '/reputation' }],
};
