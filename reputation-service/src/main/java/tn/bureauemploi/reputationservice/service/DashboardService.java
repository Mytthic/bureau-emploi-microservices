package tn.bureauemploi.reputationservice.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.reputationservice.dto.DashboardResponse;
import tn.bureauemploi.reputationservice.entity.MediationAgent;
import tn.bureauemploi.reputationservice.enums.ComplaintRequestStatus;
import tn.bureauemploi.reputationservice.enums.ComplaintStatus;
import tn.bureauemploi.reputationservice.enums.FollowUpStatus;
import tn.bureauemploi.reputationservice.enums.RecommendationStatus;
import tn.bureauemploi.reputationservice.enums.ReviewStatus;
import tn.bureauemploi.reputationservice.mapper.AgentMapper;
import tn.bureauemploi.reputationservice.repository.CandidateRecommendationRepository;
import tn.bureauemploi.reputationservice.repository.CompanyReviewRepository;
import tn.bureauemploi.reputationservice.repository.ComplaintRepository;
import tn.bureauemploi.reputationservice.repository.ComplaintRequestRepository;
import tn.bureauemploi.reputationservice.repository.EmploymentFollowUpRepository;

/** Counts what is waiting for the agent (one COUNT query per number). */
@Service
@Transactional(readOnly = true)
public class DashboardService {

	private final AgentService agentService;
	private final CompanyReviewRepository reviews;
	private final CandidateRecommendationRepository recommendations;
	private final ComplaintRequestRepository requests;
	private final ComplaintRepository complaints;
	private final EmploymentFollowUpRepository followUps;

	public DashboardService(AgentService agentService, CompanyReviewRepository reviews,
			CandidateRecommendationRepository recommendations, ComplaintRequestRepository requests,
			ComplaintRepository complaints, EmploymentFollowUpRepository followUps) {
		this.agentService = agentService;
		this.reviews = reviews;
		this.recommendations = recommendations;
		this.requests = requests;
		this.complaints = complaints;
		this.followUps = followUps;
	}

	public DashboardResponse forAgent(UUID agentKeycloakId) {
		MediationAgent agent = agentService.requireActiveAgent(agentKeycloakId);
		UUID agentId = agent.getId();
		return new DashboardResponse(
				AgentMapper.toResponse(agent),
				reviews.countByStatusIn(List.of(ReviewStatus.PENDING, ReviewStatus.DISPUTED)),
				recommendations.countByStatusIn(List.of(RecommendationStatus.PENDING, RecommendationStatus.DISPUTED)),
				requests.countByStatus(ComplaintRequestStatus.SUBMITTED),
				requests.countByAgent_IdAndStatus(agentId, ComplaintRequestStatus.UNDER_REVIEW),
				complaints.countByAgent_IdAndStatusIn(agentId, List.of(ComplaintStatus.OPEN, ComplaintStatus.IN_MEDIATION)),
				followUps.countByStatus(FollowUpStatus.PENDING_CONFIRMATION),
				followUps.countByAgent_IdAndStatus(agentId, FollowUpStatus.ACTIVE));
	}
}
