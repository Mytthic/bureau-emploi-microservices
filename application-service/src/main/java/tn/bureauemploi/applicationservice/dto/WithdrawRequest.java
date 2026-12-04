package tn.bureauemploi.applicationservice.dto;

import jakarta.validation.constraints.Size;

/** Optional body of POST /api/applications/{id}/withdraw. */
public record WithdrawRequest(

		@Size(max = 1000, message = "reason must be at most 1000 characters")
		String reason) {
}
