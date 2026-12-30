export type ReviewStatus = 'PENDING' | 'PUBLISHED' | 'REJECTED' | 'DISPUTED';

/** What everybody sees on a company page (Java record ReviewPublicResponse): no author id. */
export interface PublicReview {
  id: string;
  recruiterId: string;
  rating: number;
  comment: string;
  authorVerified: boolean;
  status: ReviewStatus;
  recruiterResponse: string | null;
  respondedAt: string | null;
  createdAt: string;
}

/** The reviews of a company page. */
export interface VisibleReview extends PublicReview {
  /** Contested once, and an agent decided to keep it: the decision is final. */
  keptAfterDispute: boolean;
}

/** What the follow-ups after hiring say about the author of a review and the company. */
export type WorkLink = 'HIRE_CONFIRMED' | 'HIRE_NOT_CONFIRMED' | 'DID_NOT_START' | 'NONE';

export const WORK_LINK_LABELS: Record<WorkLink, string> = {
  HIRE_CONFIRMED: 'Yes: an agent confirmed that this company hired the author.',
  HIRE_NOT_CONFIRMED: 'The company accepted the author, but nobody confirmed the hire yet.',
  DID_NOT_START: 'No: the company accepted the author, who never started.',
  NONE: 'Nothing on this website shows it. Ask the author for a proof, such as a contract.',
};

/** The average of the reviews of one company (Java record CompanyRating). */
export interface CompanyRating {
  recruiterId: string;
  average: number;
  reviews: number;
}

/** Full view (Java record ReviewResponse): only for the author, the agents and the admin. */
export interface CompanyReview extends PublicReview {
  /** Only for the agents and the admin. */
  workLink: WorkLink | null;
  authorKeycloakId: string;
  /** null for a review written before the names were stored. */
  authorName: string | null;
  moderationNote: string | null;
  disputeReason: string | null;
  agentId: string | null;
}

/** Body of POST /api/reviews. */
export interface ReviewCreate {
  recruiterId: string;
  rating: number;
  comment: string;
}

/** Body of POST /api/reviews/{id}/moderate. */
export interface ReviewModeration {
  decision: ModerationDecision;
  /** Did the agent check that the author really worked there? Needed to publish. */
  authorVerified: boolean;
  /** Required to reject. */
  note?: string;
}

/** The agent's decision, for reviews and recommendations. */
export type ModerationDecision = 'APPROVE' | 'REJECT';
