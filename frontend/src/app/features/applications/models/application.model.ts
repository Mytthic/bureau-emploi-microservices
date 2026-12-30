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
  /** Name of the PDF sent by the candidate (null for old applications). */
  cvFileName: string | null;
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

/** Delete: only before the recruiter opens it, or to answer a warning. After that: withdraw. */
export const canDelete = canEdit;

/** Withdraw: the recruiter has opened it and has not decided yet. */
export function canWithdraw(a: Application): boolean {
  return !canDelete(a) && !isFinal(a.status);
}

/** Name to show for the candidate: full name, else username. Never an id. */
export function candidateLabel(a: Pick<Application, 'candidateName' | 'candidateUsername'>): string {
  return a.candidateName || a.candidateUsername || 'Name not available';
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

/** The CV to send: a new PDF, or the id of a CV of "My dossier" (MS1). */
export type CvChoice = File | string;

// ------------------------------------------------------------------ interviews

export type InterviewStatus = 'SCHEDULED' | 'CONFIRMED' | 'RESCHEDULE_REQUESTED' | 'CANCELLED' | 'COMPLETED';

/** Planned and not finished: can still be rescheduled or cancelled. */
export function isOpenInterview(status: InterviewStatus): boolean {
  return status === 'SCHEDULED' || status === 'CONFIRMED' || status === 'RESCHEDULE_REQUESTED';
}
export type InterviewMode = 'ON_SITE' | 'VIDEO' | 'PHONE';
export type Recommendation = 'RECOMMENDED' | 'NEUTRAL' | 'NOT_RECOMMENDED';

export const INTERVIEW_MODE_LABELS: Record<InterviewMode, string> = {
  ON_SITE: 'On site',
  VIDEO: 'Online (Meet)',
  PHONE: 'Phone',
};

/** Link to the place on Google Maps (on-site interviews). */
export function mapsLink(location: string): string {
  return 'https://www.google.com/maps/search/?api=1&query=' + encodeURIComponent(location);
}

/** InterviewResponse */
export interface Interview {
  id: string;
  applicationId: string;
  jobOfferId: string;
  candidateUsername: string | null;
  candidateName: string | null;
  applicationStatus: ApplicationStatus;
  scheduledAt: string;
  durationMinutes: number;
  mode: InterviewMode;
  status: InterviewStatus;
  /** Online meeting (VIDEO only): a Jitsi Meet room created automatically, or the recruiter's own link. */
  meetingLink: string | null;
  /** ON_SITE: where the interview takes place. */
  location: string | null;
  /** RESCHEDULE_REQUESTED: why the candidate asked for another date, and the date they propose. */
  rescheduleReason: string | null;
  proposedAt: string | null;
  /** CANCELLED: 'CANDIDATE', 'RECRUITER' or 'SYSTEM' (closed by the final decision). */
  cancelledBy: string | null;
  recruiterKeycloakId: string;
  /** The recruiter has written the evaluation. */
  evaluated: boolean;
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
