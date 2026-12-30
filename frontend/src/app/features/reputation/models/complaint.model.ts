export type ComplaintRequestStatus = 'SUBMITTED' | 'UNDER_REVIEW' | 'APPROVED' | 'REJECTED';
export type ComplaintStatus = 'OPEN' | 'IN_MEDIATION' | 'RESOLVED' | 'ESCALATED';

export type ComplaintType =
  | 'WORKING_HOURS'
  | 'SALARY'
  | 'WORKING_CONDITIONS'
  | 'CONTRACT'
  | 'HARASSMENT'
  | 'DISCRIMINATION'
  | 'OTHER';

export type MediationActionType =
  | 'CONTACT_CANDIDATE'
  | 'CONTACT_RECRUITER'
  | 'DOCUMENT_REVIEW'
  | 'JOINT_MEETING'
  | 'PROPOSAL'
  | 'OTHER';

/** What a candidate sends to the agents, BEFORE any official complaint. */
export interface ComplaintRequest {
  id: string;
  requesterKeycloakId: string;
  targetRecruiterId: string;
  subject: string;
  description: string;
  status: ComplaintRequestStatus;
  rejectionReason: string | null;
  followUpId: string | null;
  agentId: string | null;
  agentName: string | null;
  createdAt: string;
  /** Filled once an agent opened the official complaint. */
  complaintId: string | null;
  complaintStatus: ComplaintStatus | null;
  /** How it ended, or why it was escalated. Only in the list of the candidate. */
  resolution: string | null;
  escalatedTo: string | null;
}

/** Body of POST /api/complaint-requests. */
export interface ComplaintRequestCreate {
  targetRecruiterId: string;
  subject: string;
  description: string;
  followUpId?: string;
}

/** The official, confidential complaint: only its agent and the admin can read it. */
export interface Complaint {
  id: string;
  type: ComplaintType;
  status: ComplaintStatus;
  openedAt: string;
  closedAt: string | null;
  resolution: string | null;
  escalatedTo: string | null;
  complaintRequestId: string;
  requesterKeycloakId: string;
  targetRecruiterId: string;
  subject: string;
  agentId: string;
  agentName: string;
  followUpId: string | null;
}

/** One logged intervention of the mediation. */
export interface MediationAction {
  id: string;
  complaintId: string;
  actionType: MediationActionType;
  description: string;
  actionDate: string;
  outcome: string | null;
  agentKeycloakId: string;
  /** null: written by the administrator. */
  agentName: string | null;
}

/** Body of POST /api/complaints/{id}/actions. */
export interface MediationActionCreate {
  actionType: MediationActionType;
  description: string;
  outcome?: string;
}

/** Texts shown on screen for the Java enums. */
export const COMPLAINT_TYPE_LABELS: Record<ComplaintType, string> = {
  WORKING_HOURS: 'Working hours',
  SALARY: 'Salary',
  WORKING_CONDITIONS: 'Working conditions',
  CONTRACT: 'Contract',
  HARASSMENT: 'Harassment',
  DISCRIMINATION: 'Discrimination',
  OTHER: 'Other',
};

export const ACTION_TYPE_LABELS: Record<MediationActionType, string> = {
  CONTACT_CANDIDATE: 'Contact with the candidate',
  CONTACT_RECRUITER: 'Contact with the company',
  DOCUMENT_REVIEW: 'Document review',
  JOINT_MEETING: 'Joint meeting',
  PROPOSAL: 'Proposal',
  OTHER: 'Other',
};

/** { SALARY: 'Salary' } -> [{ value: 'SALARY', label: 'Salary' }], for a select field. */
export function toOptions(labels: Record<string, string>): { value: string; label: string }[] {
  return Object.entries(labels).map(([value, label]) => ({ value, label }));
}
