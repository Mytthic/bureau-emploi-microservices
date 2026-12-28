export type ProfileStatus = 'INCOMPLETE' | 'COMPLETE';

export type SkillLevel = 'BEGINNER' | 'INTERMEDIATE' | 'ADVANCED' | 'EXPERT';

export type ContractType = 'CDI' | 'CDD' | 'STAGE' | 'FREELANCE' | 'ALTERNANCE';

export const SKILL_LEVELS: readonly { value: SkillLevel; label: string }[] = [
  { value: 'BEGINNER', label: 'Beginner' },
  { value: 'INTERMEDIATE', label: 'Intermediate' },
  { value: 'ADVANCED', label: 'Advanced' },
  { value: 'EXPERT', label: 'Expert' },
];

export const CONTRACT_TYPES: readonly { value: ContractType; label: string }[] = [
  { value: 'CDI', label: 'CDI (Permanent)' },
  { value: 'CDD', label: 'CDD (Fixed-term)' },
  { value: 'STAGE', label: 'Internship' },
  { value: 'FREELANCE', label: 'Freelance' },
  { value: 'ALTERNANCE', label: 'Work-study' },
];

export interface CandidateRequest {
  firstName: string;
  lastName: string;
  phone?: string | null;
  city?: string | null;
  educationLevel?: string | null;
}

export interface CandidateUpdateRequest {
  firstName?: string | null;
  lastName?: string | null;
  phone?: string | null;
  city?: string | null;
  educationLevel?: string | null;
}

export interface CandidateResponse {
  id: string;
  keycloakUserId: string;
  firstName: string;
  lastName: string;
  phone: string | null;
  city: string | null;
  educationLevel: string | null;
  status: ProfileStatus;
}

export interface CandidateSummary {
  id: string;
  firstName: string;
  lastName: string;
  city: string | null;
  educationLevel: string | null;
  status: ProfileStatus;
}

export interface CvResponse {
  id: string;
  fileName: string;
  isPrimary: boolean;
  uploadedAt: string;
}

export interface DiplomaRequest {
  title: string;
  institution: string;
  specialty?: string | null;
  graduationYear: number;
}

export interface DiplomaResponse {
  id: string;
  title: string;
  institution: string;
  specialty: string | null;
  graduationYear: number;
}

export interface ExperienceRequest {
  position: string;
  company: string;
  startDate: string;
  endDate?: string | null;
  description?: string | null;
}

export interface ExperienceResponse {
  id: string;
  position: string;
  company: string;
  startDate: string;
  endDate: string | null;
  description: string | null;
}

export interface SkillRequest {
  name: string;
  category?: string | null;
}

export interface SkillResponse {
  id: string;
  name: string;
  category: string | null;
}

export interface CandidateSkillRequest {
  skillId: string;
  level: SkillLevel;
  yearsExperience?: number | null;
}

export interface CandidateSkillUpdateRequest {
  level: SkillLevel;
  yearsExperience?: number | null;
}

export interface CandidateSkillResponse {
  id: string;
  skill: SkillResponse;
  level: SkillLevel;
  yearsExperience: number | null;
}

export interface JobPreferenceRequest {
  desiredPosition: string;
  preferredCity?: string | null;
  contractType: ContractType;
  remoteAccepted: boolean;
}

export interface JobPreferenceResponse {
  id: string;
  desiredPosition: string;
  preferredCity: string | null;
  contractType: ContractType;
  remoteAccepted: boolean;
}

export interface CompletionResponse {
  percentage: number;
  complete: boolean;
  missing: string[];
}

export interface CandidateProfileSummary {
  candidate: CandidateSummary;
  primaryCv: CvResponse | null;
  diplomas: DiplomaResponse[];
  experiences: ExperienceResponse[];
  skills: CandidateSkillResponse[];
  preferences: JobPreferenceResponse | null;
}
