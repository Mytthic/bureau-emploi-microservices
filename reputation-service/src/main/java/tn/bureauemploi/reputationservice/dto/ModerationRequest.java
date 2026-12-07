package tn.bureauemploi.reputationservice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.bureauemploi.reputationservice.enums.ModerationDecision;

/**
 * Body of POST /api/recommendations/{id}/moderate (Nadia):
 * { "decision": "APPROVE", "note": "Relationship confirmed" }  or  { "decision": "REJECT", "note": "..." }
 */
public record ModerationRequest(
		@NotNull(message = "decision is required (APPROVE or REJECT)") ModerationDecision decision,
		@Size(max = 1000) String note) {
}
