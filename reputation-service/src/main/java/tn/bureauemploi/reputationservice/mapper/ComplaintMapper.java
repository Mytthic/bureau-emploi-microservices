package tn.bureauemploi.reputationservice.mapper;

import tn.bureauemploi.reputationservice.dto.ActionResponse;
import tn.bureauemploi.reputationservice.dto.ComplaintRequestResponse;
import tn.bureauemploi.reputationservice.dto.ComplaintResponse;
import tn.bureauemploi.reputationservice.entity.Complaint;
import tn.bureauemploi.reputationservice.entity.ComplaintRequest;
import tn.bureauemploi.reputationservice.entity.MediationAction;

/** Converts ComplaintRequest, Complaint and MediationAction into their DTOs. */
public final class ComplaintMapper {

	private ComplaintMapper() {
	}

	/** For the agents and the admin. How a complaint ended is confidential: its own page shows it.
	 *  @param complaint the official complaint opened from this request, or null */
	public static ComplaintRequestResponse toResponse(ComplaintRequest r, Complaint complaint) {
		return toResponse(r, complaint, null, null);
	}

	/** For the candidate who sent the request: with the end of the case. */
	public static ComplaintRequestResponse toMine(ComplaintRequest r, Complaint complaint) {
		return complaint == null ? toResponse(r, null)
				: toResponse(r, complaint, complaint.getResolution(), complaint.getEscalatedTo());
	}

	private static ComplaintRequestResponse toResponse(ComplaintRequest r, Complaint complaint,
			String resolution, String escalatedTo) {
		return new ComplaintRequestResponse(r.getId(), r.getRequesterKeycloakId(), r.getTargetRecruiterId(),
				r.getSubject(), r.getDescription(), r.getStatus(), r.getRejectionReason(),
				r.getFollowUp() == null ? null : r.getFollowUp().getId(),
				r.getAgent() == null ? null : r.getAgent().getId(),
				AgentMapper.nameOf(r.getAgent()),
				r.getCreatedAt(),
				complaint == null ? null : complaint.getId(),
				complaint == null ? null : complaint.getStatus(),
				resolution, escalatedTo);
	}

	public static ComplaintResponse toResponse(Complaint c) {
		ComplaintRequest r = c.getComplaintRequest();
		return new ComplaintResponse(c.getId(), c.getType(), c.getStatus(), c.getOpenedAt(), c.getClosedAt(),
				c.getResolution(), c.getEscalatedTo(), r.getId(), r.getRequesterKeycloakId(),
				r.getTargetRecruiterId(), r.getSubject(), c.getAgent().getId(),
				AgentMapper.nameOf(c.getAgent()),
				c.getFollowUp() == null ? null : c.getFollowUp().getId());
	}

	/** @param agentName who did it, null for the administrator */
	public static ActionResponse toResponse(MediationAction a, String agentName) {
		return new ActionResponse(a.getId(), a.getComplaint().getId(), a.getActionType(), a.getDescription(),
				a.getActionDate(), a.getOutcome(), a.getAgentKeycloakId(), agentName);
	}
}
