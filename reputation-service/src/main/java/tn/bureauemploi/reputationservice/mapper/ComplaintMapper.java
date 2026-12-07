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

	/** @param complaint the official complaint opened from this request, or null */
	public static ComplaintRequestResponse toResponse(ComplaintRequest r, Complaint complaint) {
		return new ComplaintRequestResponse(r.getId(), r.getRequesterKeycloakId(), r.getTargetRecruiterId(),
				r.getSubject(), r.getDescription(), r.getStatus(), r.getRejectionReason(),
				r.getFollowUp() == null ? null : r.getFollowUp().getId(),
				r.getAgent() == null ? null : r.getAgent().getId(),
				r.getCreatedAt(),
				complaint == null ? null : complaint.getId(),
				complaint == null ? null : complaint.getStatus());
	}

	public static ComplaintResponse toResponse(Complaint c) {
		ComplaintRequest r = c.getComplaintRequest();
		return new ComplaintResponse(c.getId(), c.getType(), c.getStatus(), c.getOpenedAt(), c.getClosedAt(),
				c.getResolution(), c.getEscalatedTo(), r.getId(), r.getRequesterKeycloakId(),
				r.getTargetRecruiterId(), r.getSubject(), c.getAgent().getId(),
				c.getFollowUp() == null ? null : c.getFollowUp().getId());
	}

	public static ActionResponse toResponse(MediationAction a) {
		return new ActionResponse(a.getId(), a.getComplaint().getId(), a.getActionType(), a.getDescription(),
				a.getActionDate(), a.getOutcome(), a.getAgentKeycloakId());
	}
}
