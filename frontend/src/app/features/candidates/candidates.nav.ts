import { NavSection } from '@core/layout/nav.model';
import { Role } from '@core/auth/roles';

/**
 * MS1 candidate-service: links in the top menu.
 */
export const CANDIDATES_NAV: NavSection = {
  title: 'Candidates',
  items: [
    { label: 'My dossier', icon: 'person', route: '/candidates', roles: [Role.CANDIDAT] },
    {
      label: 'Candidate directory',
      icon: 'groups',
      route: '/candidates/directory',
      roles: [Role.RECRUTEUR, Role.AGENT_MEDIATION, Role.ADMIN],
    },
    { label: 'Skills catalogue', icon: 'psychology', route: '/candidates/skills', public: true },
  ],
};
