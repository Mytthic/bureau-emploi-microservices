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
}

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
