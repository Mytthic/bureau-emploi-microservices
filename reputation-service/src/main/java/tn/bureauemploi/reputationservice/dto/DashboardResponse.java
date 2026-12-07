package tn.bureauemploi.reputationservice.dto;

/**
 * Nadia's work summary: GET /api/mediation/dashboard
 * "...ToModerate" / "new..." / "followUpsToConfirm" = shared queues (all agents),
 * "my..." = cases this agent is in charge of.
 */
public record DashboardResponse(
		AgentResponse agent,
		long reviewsToModerate,
		long recommendationsToModerate,
		long newComplaintRequests,
		long myRequestsUnderReview,
		long myOpenComplaints,
		long followUpsToConfirm,
		long myActiveFollowUps) {
}
