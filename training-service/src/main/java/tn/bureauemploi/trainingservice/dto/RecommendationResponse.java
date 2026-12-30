package tn.bureauemploi.trainingservice.dto;

import java.util.List;

/** A training that teaches skills missing from the dossier of the candidate, and asked by open offers. */
public record RecommendationResponse(TrainingResponse training, List<String> missingSkills, int offers) {
}
