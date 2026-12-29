export type RecommendationStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'DISPUTED';

/** Limited view (Java record RecommendationView): what the candidate and the recruiters see. */
export interface RecommendationView {
  id: string;
  candidateId: string;
  professionalRelationship: string;
  content: string;
  status: RecommendationStatus;
  createdAt: string;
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
