package tn.bureauemploi.reputationservice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.bureauemploi.reputationservice.enums.ModerationDecision;

/**
 * Body of POST /api/reviews/{id}/moderate (Nadia):
 * { "decision": "APPROVE", "authorVerified": true, "note": "Work contract checked" }
 * { "decision": "REJECT",  "authorVerified": false, "note": "No proof the author worked there" }
 */
public record ReviewModerationRequest(
		@NotNull(message = "decision is required (APPROVE or REJECT)") ModerationDecision decision,
		/** Did Nadia verify that the author really worked at this company? */
		boolean authorVerified,
		/** Required when rejecting. */
		@Size(max = 1000) String note) {
}
