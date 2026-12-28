/**
 * A company review as returned by MS5 (same fields as the Java record ReviewResponse).
 * Swagger: http://localhost:8085/swagger-ui.html
 */
export type ReviewStatus = 'PENDING' | 'PUBLISHED' | 'REJECTED' | 'DISPUTED';

export interface CompanyReview {
  id: string;
  recruiterId: string;
  authorKeycloakId: string;
  rating: number;
  comment: string;
  authorVerified: boolean;
  status: ReviewStatus;
  moderationNote: string | null;
  disputeReason: string | null;
  recruiterResponse: string | null;
  respondedAt: string | null;
  agentId: string | null;
  createdAt: string;
}
