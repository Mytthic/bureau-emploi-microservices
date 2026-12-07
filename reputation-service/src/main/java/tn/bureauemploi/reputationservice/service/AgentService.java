package tn.bureauemploi.reputationservice.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.reputationservice.dto.AgentRequest;
import tn.bureauemploi.reputationservice.dto.AgentResponse;
import tn.bureauemploi.reputationservice.entity.MediationAgent;
import tn.bureauemploi.reputationservice.exception.ConflictException;
import tn.bureauemploi.reputationservice.exception.NotFoundException;
import tn.bureauemploi.reputationservice.mapper.AgentMapper;
import tn.bureauemploi.reputationservice.repository.MediationAgentRepository;

/**
 * Business logic for mediation agents.
 * The controller only receives HTTP requests; all the rules are here.
 */
@Service
@Transactional   // each public method runs in one database transaction
public class AgentService {

	private final MediationAgentRepository agents;

	public AgentService(MediationAgentRepository agents) {   // dependency injection by constructor
		this.agents = agents;
	}

	/** The logged-in agent creates her own profile. Only one profile per Keycloak account. */
	public AgentResponse createMyProfile(UUID keycloakUserId, AgentRequest request) {
		if (agents.existsByKeycloakUserId(keycloakUserId)) {
			throw new ConflictException("You already have an agent profile");
		}
		MediationAgent agent = new MediationAgent();
		agent.setKeycloakUserId(keycloakUserId);
		agent.setFirstName(request.firstName());
		agent.setLastName(request.lastName());
		agent.setSpecialty(request.specialty());
		return AgentMapper.toResponse(agents.save(agent));
	}

	@Transactional(readOnly = true)
	public AgentResponse getMyProfile(UUID keycloakUserId) {
		return AgentMapper.toResponse(findByKeycloakUserId(keycloakUserId));
	}

	/** All agents, or only active / inactive ones if "active" is given. */
	@Transactional(readOnly = true)
	public List<AgentResponse> findAll(Boolean active) {
		List<MediationAgent> list = (active == null) ? agents.findAll() : agents.findByActive(active);
		return list.stream().map(AgentMapper::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public AgentResponse findById(UUID id) {
		return AgentMapper.toResponse(agents.findById(id)
				.orElseThrow(() -> new NotFoundException("Agent " + id + " not found")));
	}

	/** ADMIN activates or deactivates an agent. */
	public AgentResponse setActive(UUID id, boolean active) {
		MediationAgent agent = agents.findById(id)
				.orElseThrow(() -> new NotFoundException("Agent " + id + " not found"));
		agent.setActive(active);
		// no save() needed: inside a transaction, JPA saves the changes of a loaded entity automatically
		return AgentMapper.toResponse(agent);
	}

	/**
	 * Used by the next steps (moderation, complaints...): the caller must have an
	 * ACTIVE agent profile before doing agent work. Returns the entity, not a DTO.
	 */
	@Transactional(readOnly = true)
	public MediationAgent requireActiveAgent(UUID keycloakUserId) {
		MediationAgent agent = findByKeycloakUserId(keycloakUserId);
		if (!agent.isActive()) {
			throw new ConflictException("Your agent profile is deactivated");
		}
		return agent;
	}

	private MediationAgent findByKeycloakUserId(UUID keycloakUserId) {
		return agents.findByKeycloakUserId(keycloakUserId)
				.orElseThrow(() -> new NotFoundException(
						"No agent profile for this user: create it with POST /api/agents/me"));
	}
}
