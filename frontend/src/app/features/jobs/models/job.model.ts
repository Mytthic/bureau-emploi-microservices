import { CONTRACT_TYPES } from '@features/candidates/models/candidate.model';

export type VerificationStatus = 'PENDING' | 'VERIFIED' | 'REJECTED';
export type JobOfferStatus =
  | 'DRAFT'
  | 'PENDING'
  | 'APPROVED'
  | 'PUBLISHED'
  | 'CLOSED'
  | 'EXPIRED'
  | 'REJECTED';

export interface Recruiter {
  id: string;
  keycloakUserId: string;
  firstName: string;
  lastName: string;
  companyName: string;
  registrationNumber: string;
  companySector: string;
  address: string;
  verificationStatus: VerificationStatus;
  /** Why the administrator refused the company. */
  rejectionReason: string | null;
}

export interface JobCategory {
  id: string;
  name: string;
  description: string | null;
}

export interface RequiredSkill {
  id: string;
  skillCode: string;
  skillName: string;
  requiredLevel: number;
  mandatory: boolean;
}

export interface JobOffer {
  id: string;
  title: string;
  description: string;
  location: string;
  contractType: string;
  salaryMin: number | null;
  salaryMax: number | null;
  deadline: string | null;
  status: JobOfferStatus;
  recruiterId: string;
  companyName: string;
  categoryId: string;
  categoryName: string;
  requiredSkills: RequiredSkill[];
  publishedAt: string | null;
  /** Only while the offer is refused: what to correct. */
  rejectionReason: string | null;
}

/** The required skills of an offer that the candidate has, and the ones that are missing. */
export interface JobMatch {
  jobId: string;
  matched: string[];
  missing: string[];
}

export function contractLabel(code: string): string {
  return CONTRACT_TYPES.find((type) => type.value === code)?.label ?? code;
}

/** "1,500 – 2,500 TND per month", "From 1,500 TND per month"... or '' when no salary was given. */
export function salaryText({ salaryMin: min, salaryMax: max }: Pick<JobOffer, 'salaryMin' | 'salaryMax'>): string {
  const money = (amount: number) => amount.toLocaleString('en-US');
  if (min === null && max === null) return '';
  let text: string;
  if (min === null) text = `Up to ${money(max!)}`;
  else if (max === null) text = `From ${money(min)}`;
  else text = min === max ? money(min) : `${money(min)} – ${money(max)}`;
  return `${text} TND per month`;
}

/** "Published today", "Published 2 days ago"... and the date after one month. */
export function publishedText(publishedAt: string | null, now = new Date()): string {
  if (!publishedAt) return '';
  const date = new Date(publishedAt);
  const midnight = (d: Date) => new Date(d.getFullYear(), d.getMonth(), d.getDate()).getTime();
  const days = Math.round((midnight(now) - midnight(date)) / 86_400_000);
  if (days <= 0) return 'Published today';
  if (days === 1) return 'Published yesterday';
  if (days <= 30) return `Published ${days} days ago`;
  return `Published on ${date.toLocaleDateString('en-US', { dateStyle: 'medium' })}`;
}

/** Over: the candidates cannot apply any more. */
export const isClosedOffer = ({ status }: Pick<JobOffer, 'status'>): boolean =>
  status === 'CLOSED' || status === 'EXPIRED';

export interface JobOfferHistory {
  id: string;
  oldStatus: JobOfferStatus | null;
  newStatus: JobOfferStatus;
  changedBy: string;
  changedAt: string;
  reason: string | null;
}

export interface RecruiterRequest {
  firstName: string;
  lastName: string;
  companyName: string;
  registrationNumber: string;
  companySector: string;
  address: string;
}

export interface RequiredSkillRequest {
  skillCode: string;
  skillName: string;
  requiredLevel: number;
  mandatory: boolean;
}

export interface JobOfferRequest {
  title: string;
  description: string;
  location: string;
  contractType: string;
  salaryMin: number | null;
  salaryMax: number | null;
  deadline: string | null;
  categoryId: string;
  requiredSkills: RequiredSkillRequest[];
}

export interface JobCategoryRequest {
  name: string;
  description: string;
}
