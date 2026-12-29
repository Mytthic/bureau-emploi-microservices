/** Profile of a mediation agent (Java record AgentResponse). */
export interface Agent {
  id: string;
  keycloakUserId: string;
  firstName: string;
  lastName: string;
  specialty: string | null;
  active: boolean;
}

/** Body of POST /api/agents/me. */
export interface AgentCreate {
  firstName: string;
  lastName: string;
  specialty?: string;
}

/** GET /api/mediation/dashboard: what is waiting for the agent. */
export interface Dashboard {
  agent: Agent;
  reviewsToModerate: number;
  recommendationsToModerate: number;
  newComplaintRequests: number;
  myRequestsUnderReview: number;
  myOpenComplaints: number;
  followUpsToConfirm: number;
  myActiveFollowUps: number;
}
