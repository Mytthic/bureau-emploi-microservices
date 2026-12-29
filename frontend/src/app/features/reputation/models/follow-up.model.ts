export type FollowUpStatus = 'PENDING_CONFIRMATION' | 'ACTIVE' | 'CLOSED';

/** Follow-up of a candidate after being hired (Java record FollowUpResponse). */
export interface FollowUp {
  id: string;
  applicationId: string;
  candidateId: string;
  recruiterId: string;
  status: FollowUpStatus;
  hireConfirmedAt: string | null;
  notes: string | null;
  /** Empty when the follow-up was created by an event: the first agent who confirms takes it. */
  agentId: string | null;
  createdAt: string;
}

/** Body of POST /api/follow-ups. */
export interface FollowUpCreate {
  applicationId: string;
  candidateId: string;
  recruiterId: string;
  notes?: string;
}
