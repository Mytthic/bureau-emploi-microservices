package tn.bureauemploi.reputationservice.service;

import java.util.List;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.reputationservice.dto.AgentRequest;
import tn.bureauemploi.reputationservice.dto.AgentResponse;
import tn.bureauemploi.reputationservice.entity.MediationAgent;
import tn.bureauemploi.reputationservice.exception.ConflictException;
import tn.bureauemploi.reputationservice.exception.NotFoundException;
import tn.bureauemploi.reputationservice.mapper.AgentMapper;
import tn.bureauemploi.reputationservice.messaging.event.ReputationEvent;
import tn.bureauemploi.reputationservice.repository.MediationAgentRepository;

/**
 * Business logic for mediation agents.
 * The controller only receives HTTP requests; all the rules are here.
 */
@Service
@Transactional   // each public method runs in one database transaction
public class AgentService {

	private final MediationAgentRepository agents;
	private final OpenCases openCases;
	private final ApplicationEventPublisher events;

	/** Dependency injection by constructor. */
	public AgentService(MediationAgentRepository agents, OpenCases openCases, ApplicationEventPublisher events) {
		this.agents = agents;
		this.openCases = openCases;
		this.events = events;
	}

	/** The logged-in agent creates her own profile. Only one profile per Keycloak account. */
	public AgentResponse createMyProfile(UUID keycloakUserId, AgentRequest request) {
		if (agents.existsByKeycloakUserId(keycloakUserId)) {
			throw new ConflictException("You already have an agent profile");
		}
		MediationAgent agent = new MediationAgent();
		agent.setKeycloakUserId(keycloakUserId);
		copy(request, agent);
		return response(agents.save(agent));
	}

	/** The logged-in agent changes her own profile. "active" does not change: only the admin decides it. */
	public AgentResponse updateMyProfile(UUID keycloakUserId, AgentRequest request) {
		MediationAgent agent = findByKeycloakUserId(keycloakUserId);
		copy(request, agent);
		return response(agent);   // no save(): JPA saves the changes of a loaded entity
	}

	@Transactional(readOnly = true)
	public AgentResponse getMyProfile(UUID keycloakUserId) {
		return response(findByKeycloakUserId(keycloakUserId));
	}

	/** All agents, or only active / inactive ones if "active" is given. */
	@Transactional(readOnly = true)
	public List<AgentResponse> findAll(Boolean active) {
		List<MediationAgent> list = (active == null) ? agents.findAll() : agents.findByActive(active);
		return list.stream().map(this::response).toList();
	}

	@Transactional(readOnly = true)
	public AgentResponse findById(UUID id) {
		return response(get(id));
	}

	/** ADMIN activates or deactivates an agent. */
	public AgentResponse setActive(UUID id, boolean active) {
		MediationAgent agent = get(id);
		if (active && !agent.isAccountActive()) {
			throw new ConflictException("The account of this agent is closed or blocked");
		}
		if (agent.isActive() != active) {
			agent.setActive(active);
			events.publishEvent(ReputationEvent.forAgent(active ? "agent.activated" : "agent.deactivated",
					agent.getKeycloakUserId()));
		}
		// no save() needed: inside a transaction, JPA saves the changes of a loaded entity automatically
		return response(agent);
	}

	/** ADMIN gives all the open cases of an agent to another one. */
	public AgentResponse transfer(UUID adminKeycloakId, UUID fromId, UUID toId) {
		MediationAgent from = get(fromId);
		MediationAgent to = get(toId);
		if (from.getId().equals(to.getId())) {
			throw new ConflictException("Choose another agent");
		}
		if (!to.isActive() || !to.isAccountActive()) {
			throw new ConflictException("This agent is not active");
		}
		if (openCases.count(fromId) > 0) {
			openCases.move(from, to, adminKeycloakId);
			events.publishEvent(ReputationEvent.forAgent("agent.cases-received", to.getKeycloakUserId()));
		}
		return response(from);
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

	private MediationAgent get(UUID id) {
		return agents.findById(id).orElseThrow(() -> new NotFoundException("Agent " + id + " not found"));
	}

	private AgentResponse response(MediationAgent agent) {
		return AgentMapper.toResponse(agent, openCases.count(agent.getId()));
	}

	private static void copy(AgentRequest request, MediationAgent agent) {
		agent.setFirstName(request.firstName().trim());
		agent.setLastName(request.lastName().trim());
		agent.setSpecialty(request.specialty());
	}

	private MediationAgent findByKeycloakUserId(UUID keycloakUserId) {
		return agents.findByKeycloakUserId(keycloakUserId)
				.orElseThrow(() -> new NotFoundException(
						"No agent profile for this user: create it with POST /api/agents/me"));
	}
}
