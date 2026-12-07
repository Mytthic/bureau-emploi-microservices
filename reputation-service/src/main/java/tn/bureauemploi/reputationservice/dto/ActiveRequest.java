package tn.bureauemploi.reputationservice.dto;

import jakarta.validation.constraints.NotNull;

/** Body of PATCH /api/agents/{id}/active : { "active": false } */
public record ActiveRequest(@NotNull(message = "active is required") Boolean active) {
}
