package tn.bureauemploi.trainingservice.dto;

import java.util.List;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TrainingRequest(
		@NotBlank @Size(max = 150) String title,
		@NotBlank @Size(max = 4000) String description,
		@NotBlank @Size(max = 100) String category,
		@NotNull @Min(1) @Max(2000) Integer durationHours,
		@Size(max = 1000) String prerequisites,
		@Size(max = 15) List<@NotBlank @Size(max = 100) String> skills) {
}
