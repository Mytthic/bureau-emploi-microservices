/**
 * MS3 application-service: the data returned by the API (same fields as the Java records).
 * Swagger: http://localhost:8083/swagger-ui.html
 */

export type ApplicationStatus =
  | 'SUBMITTED'
  | 'UNDER_REVIEW'
  | 'SHORTLISTED'
  | 'INTERVIEWING'
  | 'ACCEPTED'
  | 'REJECTED'
  | 'WITHDRAWN';

/** ACCEPTED, REJECTED and WITHDRAWN are final: nothing can change after them. */
export const FINAL_STATUSES: ApplicationStatus[] = ['ACCEPTED', 'REJECTED', 'WITHDRAWN'];

export function isFinal(status: ApplicationStatus): boolean {
  return FINAL_STATUSES.includes(status);
}

/** ApplicationResponse */
export interface Application {
  id: string;
  candidateId: string;
  /** Keycloak username ("ahmed"), copied when applying. null for older applications. */
  candidateUsername: string | null;
  /** Full name ("Ahmed Candidat"), copied when applying. null for older applications. */
  candidateName: string | null;
  jobOfferId: string;
  cvId: string;
  submittedCvRef: string;
  coverLetter: string | null;
  status: ApplicationStatus;
  appliedAt: string;
  /** true = an ADMIN put a warning: the recruiter no longer sees it, the candidate can edit or delete it. */
  warned: boolean;
  warningReason: string | null;
  warnedAt: string | null;
}

/** The candidate can edit while SUBMITTED, or while a warning is on it (editing lifts the warning). */
export function canEdit(a: Application): boolean {
  return a.status === 'SUBMITTED' || (a.warned && !isFinal(a.status));
}

/** The candidate can delete their application, except once ACCEPTED. */
export function canDelete(a: Application): boolean {
  return a.status !== 'ACCEPTED';
}

/** Name to show for the candidate: full name, else username, else the start of the id. */
export function candidateLabel(a: Pick<Application, 'candidateId' | 'candidateName' | 'candidateUsername'>): string {
  return a.candidateName || a.candidateUsername || a.candidateId.slice(0, 8);
}

/** ApplicationHistoryResponse: one status change. */
export interface ApplicationHistory {
  id: string;
  oldStatus: ApplicationStatus | null;
  newStatus: ApplicationStatus;
  changedBy: string;
  changedAt: string;
  comment: string | null;
}

/** Body of POST /api/applications and PUT /api/applications/{id}. */
export interface ApplicationRequest {
  jobOfferId?: string;
  cvId: string;
  coverLetter?: string | null;
}

// ------------------------------------------------------------------ interviews

export type InterviewStatus = 'SCHEDULED' | 'CONFIRMED' | 'CANCELLED' | 'COMPLETED';
export type InterviewMode = 'ON_SITE' | 'VIDEO' | 'PHONE';
export type Recommendation = 'RECOMMENDED' | 'NEUTRAL' | 'NOT_RECOMMENDED';

export const INTERVIEW_MODE_LABELS: Record<InterviewMode, string> = {
  ON_SITE: 'On site',
  VIDEO: 'Video call',
  PHONE: 'Phone',
};

/** InterviewResponse */
export interface Interview {
  id: string;
  applicationId: string;
  scheduledAt: string;
  durationMinutes: number;
  mode: InterviewMode;
  status: InterviewStatus;
  /** Online meeting (VIDEO only): a Jitsi Meet room created automatically, or the recruiter's own link. */
  meetingLink: string | null;
  recruiterKeycloakId: string;
}

/** EvaluationResponse */
export interface Evaluation {
  id: string;
  interviewId: string;
  score: number;
  feedback: string | null;
  recommendation: Recommendation;
  evaluatorKeycloakId: string;
  evaluatedAt: string;
}
