import { NavSection } from '@core/layout/nav.model';
import { Role } from '@core/auth/roles';

/** MS4 training-service: our links in the top menu. Each role sees only its own pages. */
export const TRAININGS_NAV: NavSection = {
  title: 'Trainings',
  items: [
    { label: 'Trainings', icon: 'school', route: '/trainings', public: true },
    {
      label: 'My enrollments',
      icon: 'assignment_ind',
      route: '/trainings/my-enrollments',
      roles: [Role.CANDIDAT],
    },
    {
      label: 'Trainer space',
      icon: 'co_present',
      route: '/trainings/trainer',
      roles: [Role.FORMATEUR],
    },
    {
      label: 'Trainings to approve',
      icon: 'fact_check',
      route: '/trainings/admin',
      roles: [Role.ADMIN],
    },
    // The page stays public (the QR code opens it). A candidate or a trainer does not need the link.
    {
      label: 'Check a certificate',
      icon: 'verified',
      route: '/trainings/verify',
      public: true,
      roles: [Role.RECRUTEUR, Role.AGENT_MEDIATION, Role.ADMIN],
    },
  ],
};
