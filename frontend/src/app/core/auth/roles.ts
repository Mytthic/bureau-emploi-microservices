/**
 * The 5 realm roles defined in Keycloak (realm `bureau-emploi`).
 * They arrive in the token under `realm_access.roles`.
 * Always use these constants instead of typing the string by hand.
 */
export const Role = {
  CANDIDAT: 'CANDIDAT',
  RECRUTEUR: 'RECRUTEUR',
  FORMATEUR: 'FORMATEUR',
  AGENT_MEDIATION: 'AGENT_MEDIATION',
  ADMIN: 'ADMIN',
} as const;

export type Role = (typeof Role)[keyof typeof Role];

export const ALL_ROLES: Role[] = Object.values(Role);

/** Human-friendly labels, used in the header and badges. */
export const ROLE_LABELS: Record<Role, string> = {
  CANDIDAT: 'Candidate',
  RECRUTEUR: 'Recruiter',
  FORMATEUR: 'Trainer',
  AGENT_MEDIATION: 'Mediation agent',
  ADMIN: 'Administrator',
};
