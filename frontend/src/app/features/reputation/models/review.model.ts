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

/** Full view (Java record ReviewResponse): only for the author, the agents and the admin. */
export interface CompanyReview extends PublicReview {
  authorKeycloakId: string;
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
