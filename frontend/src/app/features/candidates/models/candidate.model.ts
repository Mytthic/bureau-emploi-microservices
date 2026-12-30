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

/** Same list as EDUCATION_LEVELS in CandidateDtos.java. */
export const EDUCATION_LEVELS: readonly string[] = [
  'Secondary school',
  'Baccalaureate',
  'Vocational diploma',
  'Bachelor',
  'Master',
  'Engineer',
  'PhD',
  'Other',
];

/** Between 8 and 15 digits, like "20 123 456" or "+216 20 123 456". Same rule as in CandidateDtos.java. */
export const PHONE_PATTERN = /^\+?(?:[ ().-]*[0-9]){8,15}$/;
export const PHONE_MESSAGE = 'Not valid. Example: +216 20 123 456';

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
  visibleToRecruiters?: boolean;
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
  visibleToRecruiters: boolean;
}

export interface CandidateSummary {
  id: string;
  firstName: string;
  lastName: string;
  city: string | null;
  educationLevel: string | null;
  status: ProfileStatus;
}

/** One line of the directory. */
export interface CandidateListItem extends CandidateSummary {
  skills: string[];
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

export interface SkillResponse {
  id: string;
  name: string;
  category: string | null;
}

export interface CandidateSkillRequest {
  name: string;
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
  /** The id stored by the other services (Keycloak). Never shown on screen. */
  userId: string;
  candidate: CandidateSummary;
  primaryCv: CvResponse | null;
  diplomas: DiplomaResponse[];
  experiences: ExperienceResponse[];
  skills: CandidateSkillResponse[];
  preferences: JobPreferenceResponse | null;
  certificates: CertificateResponse[];
}

/** Earned in a training of the platform. The code opens the page that checks it. */
export interface CertificateResponse {
  id: string;
  trainingTitle: string;
  issueDate: string;
  verificationCode: string;
}
