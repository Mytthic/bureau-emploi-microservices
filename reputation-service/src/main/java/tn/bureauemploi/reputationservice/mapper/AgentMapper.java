package tn.bureauemploi.reputationservice.mapper;

import tn.bureauemploi.reputationservice.dto.AgentResponse;
import tn.bureauemploi.reputationservice.entity.MediationAgent;

/** Converts the MediationAgent entity into the AgentResponse DTO. */
public final class AgentMapper {

	private AgentMapper() {
	}

	public static AgentResponse toResponse(MediationAgent a, long openCases) {
		return new AgentResponse(a.getId(), a.getKeycloakUserId(), a.getFirstName(),
				a.getLastName(), a.getSpecialty(), a.isActive(), a.isAccountActive(), openCases);
	}

	/** "Nadia Ben Salah", or null if nobody is in charge yet. */
	public static String nameOf(MediationAgent a) {
		return a == null ? null : a.getFirstName() + " " + a.getLastName();
	}
}
