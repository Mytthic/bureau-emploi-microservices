import { NavSection } from '@core/layout/nav.model';

/**
 * MS4 training-service: the links of YOUR section in the top menu.
 * 1 link = a simple link in the menu; 2 links or more = a dropdown named after `title`.
 * Add one line per page. Who sees each link: public: GET /api/trainings/** is open to visitors in the gateway.
 */
export const TRAININGS_NAV: NavSection = {
  title: 'Trainings',
  items: [{ label: 'Trainings', icon: 'school', route: '/trainings', public: true }],
};
