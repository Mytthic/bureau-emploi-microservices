import { BadgeTone } from '@shared/ui/status-badge/status-badge';

/** Same fields as the Java DTOs of training-service (see http://localhost:8084/swagger-ui.html). */

export type TrainingStatus = 'DRAFT' | 'APPROVED' | 'PUBLISHED' | 'ARCHIVED';
export type SessionStatus = 'SCHEDULED' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELLED';
export type SessionMode = 'ONSITE' | 'ONLINE' | 'HYBRID';
export type EnrollmentStatus = 'REGISTERED' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELLED';
export type FinalResult = 'PASSED' | 'FAILED';

export interface Trainer {
  id: string;
  keycloakUserId: string;
  firstName: string;
  lastName: string;
  specialty: string;
  qualification: string | null;
  active: boolean;
}

export type TrainerRequest = Pick<
  Trainer,
  'firstName' | 'lastName' | 'specialty' | 'qualification'
>;

export interface Training {
  id: string;
  title: string;
  description: string;
  category: string;
  durationHours: number;
  prerequisites: string | null;
  status: TrainingStatus;
  trainerId: string;
  trainerName: string;
  createdAt: string;
}

export type TrainingRequest = Pick<
  Training,
  'title' | 'description' | 'category' | 'durationHours' | 'prerequisites'
>;

export interface TrainingSession {
  id: string;
  trainingId: string;
  trainingTitle: string;
  trainerId: string;
  trainerName: string;
  startDate: string;
  endDate: string;
  capacity: number;
  seatsTaken: number;
  seatsLeft: number;
  location: string | null;
  mode: SessionMode;
  status: SessionStatus;
}

export type SessionRequest = Pick<
  TrainingSession,
  'startDate' | 'endDate' | 'capacity' | 'location' | 'mode'
>;

export interface Enrollment {
  id: string;
  sessionId: string;
  trainingId: string;
  trainingTitle: string;
  startDate: string;
  endDate: string;
  candidateId: string;
  candidateName: string;
  enrollmentDate: string;
  status: EnrollmentStatus;
  progressPercentage: number;
  finalResult: FinalResult | null;
  certificateId: string | null;
}

export interface Certificate {
  id: string;
  certificateNumber: string;
  verificationCode: string;
}

export interface Verification {
  valid: boolean;
  certificateNumber: string;
  issueDate: string;
  candidateName: string;
  trainingTitle: string;
  durationHours: number;
}

export const MODE_LABELS: Record<SessionMode, string> = {
  ONSITE: 'On site',
  ONLINE: 'Online',
  HYBRID: 'Hybrid',
};

/** Colours of our statuses that are not in the shared badge list yet. */
const TONES: Record<string, BadgeTone> = {
  REGISTERED: 'info',
  IN_PROGRESS: 'warning',
  COMPLETED: 'success',
  PASSED: 'success',
  FAILED: 'danger',
  APPROVED: 'info',
};

export const toneOf = (status: string): BadgeTone | undefined => TONES[status];

/** Date -> "2027-01-31" in the user's own time zone (toISOString() could give the day before). */
export function toIsoDate(date: Date): string {
  const two = (n: number) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${two(date.getMonth() + 1)}-${two(date.getDate())}`;
}

export const todayIso = (): string => toIsoDate(new Date());
