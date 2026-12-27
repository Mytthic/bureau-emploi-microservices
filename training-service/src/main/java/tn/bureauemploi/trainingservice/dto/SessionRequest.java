package tn.bureauemploi.trainingservice.dto;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.bureauemploi.trainingservice.enums.SessionMode;

/** trainerId is optional: by default the trainer who created the training runs the session. */
public record SessionRequest(
		@NotNull @FutureOrPresent LocalDate startDate,
		@NotNull LocalDate endDate,
		@NotNull @Min(1) @Max(1000) Integer capacity,
		@Size(max = 255) String location,
		@NotNull SessionMode mode,
		UUID trainerId) {
}
