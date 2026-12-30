package tn.bureauemploi.reputationservice.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;

import tn.bureauemploi.reputationservice.entity.Complaint;
import tn.bureauemploi.reputationservice.entity.ComplaintRequest;
import tn.bureauemploi.reputationservice.entity.EmploymentFollowUp;
import tn.bureauemploi.reputationservice.entity.MediationAction;
import tn.bureauemploi.reputationservice.entity.MediationAgent;
import tn.bureauemploi.reputationservice.enums.ComplaintRequestStatus;
import tn.bureauemploi.reputationservice.enums.ComplaintStatus;
import tn.bureauemploi.reputationservice.enums.FollowUpStatus;
import tn.bureauemploi.reputationservice.enums.MediationActionType;
import tn.bureauemploi.reputationservice.mapper.AgentMapper;
import tn.bureauemploi.reputationservice.repository.ComplaintRepository;
import tn.bureauemploi.reputationservice.repository.ComplaintRequestRepository;
import tn.bureauemploi.reputationservice.repository.EmploymentFollowUpRepository;
import tn.bureauemploi.reputationservice.repository.MediationActionRepository;

/**
 * What an agent still has to finish: requests under review, open complaints and follow-ups.
 * Only the agent in charge can work on a case, so the admin moves them when the agent leaves.
 */
@Component
class OpenCases {

	private static final List<ComplaintStatus> OPEN = List.of(ComplaintStatus.OPEN, ComplaintStatus.IN_MEDIATION);

	private final ComplaintRequestRepository requests;
	private final ComplaintRepository complaints;
	private final EmploymentFollowUpRepository followUps;
	private final MediationActionRepository actions;

	OpenCases(ComplaintRequestRepository requests, ComplaintRepository complaints,
			EmploymentFollowUpRepository followUps, MediationActionRepository actions) {
		this.requests = requests;
		this.complaints = complaints;
		this.followUps = followUps;
		this.actions = actions;
	}

	long count(UUID agentId) {
		return requests.countByAgent_IdAndStatus(agentId, ComplaintRequestStatus.UNDER_REVIEW)
				+ complaints.countByAgent_IdAndStatusIn(agentId, OPEN)
				+ followUps.countByAgent_IdAndStatusNot(agentId, FollowUpStatus.CLOSED);
	}

	/** Called inside the transaction of AgentService: all the cases move, or none. */
	void move(MediationAgent from, MediationAgent to, UUID adminKeycloakId) {
		for (ComplaintRequest r : requests.findByAgent_IdAndStatus(from.getId(), ComplaintRequestStatus.UNDER_REVIEW)) {
			r.setAgent(to);
		}
		for (Complaint c : complaints.findByAgent_IdAndStatusIn(from.getId(), OPEN)) {
			c.setAgent(to);
			c.getComplaintRequest().setAgent(to);
			actions.save(transferred(c, from, to, adminKeycloakId));   // the log keeps who had it before
		}
		for (EmploymentFollowUp f : followUps.findByAgent_IdAndStatusNot(from.getId(), FollowUpStatus.CLOSED)) {
			f.setAgent(to);
		}
	}

	private static MediationAction transferred(Complaint c, MediationAgent from, MediationAgent to, UUID adminKeycloakId) {
		MediationAction a = new MediationAction();
		a.setComplaint(c);
		a.setActionType(MediationActionType.OTHER);
		a.setDescription("Case transferred from " + AgentMapper.nameOf(from) + " to " + AgentMapper.nameOf(to));
		a.setAgentKeycloakId(adminKeycloakId);
		return a;
	}
}
