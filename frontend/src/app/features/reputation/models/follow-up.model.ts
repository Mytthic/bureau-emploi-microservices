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
  agentName: string | null;
  createdAt: string;
}

/** What the candidate sees (Java record MyFollowUpResponse): not the notes of the agents. */
export interface MyFollowUp {
  id: string;
  recruiterId: string;
  status: FollowUpStatus;
  hireConfirmedAt: string | null;
  agentName: string | null;
  createdAt: string;
  /** The candidate has already written a review about this company. */
  reviewed: boolean;
}

/** The status to show. Closed without a confirmed hire = the person never started. */
export function followUpStatus(item: Pick<FollowUp, 'status' | 'hireConfirmedAt'>): string {
  return item.status === 'CLOSED' && !item.hireConfirmedAt ? 'DID_NOT_START' : item.status;
}
