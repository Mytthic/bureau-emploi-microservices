import { Role } from '@core/auth/roles';
import { NavSection } from '@core/layout/nav.model';

const STAFF = [Role.AGENT_MEDIATION, Role.ADMIN];

/** MS5 reputation-service: the links of this section in the top menu, with who sees them. */
export const REPUTATION_NAV: NavSection = {
  title: 'Reputation',
  items: [
    { label: 'Reviews & mediation', icon: 'handshake', route: '/reputation' },
    {
      label: 'Company reviews',
      icon: 'apartment',
      route: '/reputation/company-reviews',
      public: true,
    },

    // Candidates and recruiters
    {
      label: 'My reviews',
      icon: 'rate_review',
      route: '/reputation/my-reviews',
      roles: [Role.CANDIDAT],
    },
    {
      label: 'Recommendations',
      icon: 'recommend',
      route: '/reputation/recommendations',
      roles: [Role.CANDIDAT, Role.RECRUTEUR],
    },
    {
      label: 'My requests for help',
      icon: 'support_agent',
      route: '/reputation/my-complaint-requests',
      roles: [Role.CANDIDAT],
    },
    {
      label: 'My follow-ups',
      icon: 'work_history',
      route: '/reputation/my-follow-ups',
      roles: [Role.CANDIDAT],
    },

    // Mediation agents and admin
    {
      label: 'Check the reviews',
      icon: 'reviews',
      route: '/reputation/review-moderation',
      roles: STAFF,
    },
    {
      label: 'Check the recommendations',
      icon: 'recommend',
      route: '/reputation/recommendation-moderation',
      roles: STAFF,
    },
    {
      label: 'Complaint requests',
      icon: 'mark_email_unread',
      route: '/reputation/complaint-requests',
      roles: STAFF,
    },
    { label: 'Complaints', icon: 'gavel', route: '/reputation/complaints', roles: STAFF },
    { label: 'Follow-ups', icon: 'work_history', route: '/reputation/follow-ups', roles: STAFF },
    { label: 'Mediation agents', icon: 'badge', route: '/reputation/agents', roles: [Role.ADMIN] },
  ],
};
