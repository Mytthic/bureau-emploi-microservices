package tn.bureauemploi.trainingservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Why the admin refuses a training: the trainer reads it and corrects. */
public record RejectionRequest(@NotBlank @Size(max = 500) String reason) {
}
