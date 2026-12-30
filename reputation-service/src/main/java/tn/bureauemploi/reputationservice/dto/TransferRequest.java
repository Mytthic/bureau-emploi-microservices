package tn.bureauemploi.reputationservice.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;

/** Body of POST /api/agents/{id}/transfer: the agent who receives the open cases. */
public record TransferRequest(@NotNull(message = "agentId is required") UUID agentId) {
}
