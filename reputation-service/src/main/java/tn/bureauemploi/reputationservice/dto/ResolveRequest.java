package tn.bureauemploi.reputationservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body of POST /api/complaints/{id}/resolve : { "resolution": "The company fixed the schedule..." } */
public record ResolveRequest(
		@NotBlank(message = "resolution is required") @Size(max = 4000) String resolution) {
}
