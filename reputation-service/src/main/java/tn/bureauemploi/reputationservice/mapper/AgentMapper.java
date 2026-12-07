package tn.bureauemploi.reputationservice.mapper;

import tn.bureauemploi.reputationservice.dto.AgentResponse;
import tn.bureauemploi.reputationservice.entity.MediationAgent;

/** Converts the MediationAgent entity into the AgentResponse DTO. */
public final class AgentMapper {

	private AgentMapper() {
	}

	public static AgentResponse toResponse(MediationAgent a) {
		return new AgentResponse(a.getId(), a.getKeycloakUserId(), a.getFirstName(),
				a.getLastName(), a.getSpecialty(), a.isActive());
	}
}
