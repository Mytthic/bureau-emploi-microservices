package tn.bureauemploi.jobservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The recruiter must know what to correct: a refusal always has a reason. */
public record RejectionRequest(@NotBlank @Size(max = 250) String reason) {
}
