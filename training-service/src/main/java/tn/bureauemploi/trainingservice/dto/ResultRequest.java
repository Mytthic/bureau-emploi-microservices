package tn.bureauemploi.trainingservice.dto;

import jakarta.validation.constraints.NotNull;
import tn.bureauemploi.trainingservice.enums.FinalResult;

public record ResultRequest(@NotNull FinalResult finalResult) {
}
