export type RecommendationStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'DISPUTED';

/** Limited view (Java record RecommendationView): what the candidate and the recruiters see. */
export interface RecommendationView {
  id: string;
  candidateId: string;
  professionalRelationship: string;
  content: string;
  status: RecommendationStatus;
  createdAt: string;
  /** Empty for the recommendations written before the names were saved. */
  authorName: string | null;
  authorCompany: string | null;
}

/** What the candidate and the recruiters receive. */
export interface SignedRecommendation extends RecommendationView {
  /** Contested once, and an agent decided to keep it: the decision is final. */
  keptAfterDispute: boolean;
}

/** Full view (Java record RecommendationResponse): for the author, the agents and the admin. */
export interface Recommendation extends RecommendationView {
  authorKeycloakId: string;
  moderationNote: string | null;
  disputeReason: string | null;
  agentId: string | null;
}

/** Body of POST /api/recommendations. */
export interface RecommendationCreate {
  candidateId: string;
  professionalRelationship: string;
  content: string;
}
