package tn.bureauemploi.jobservice.dto;

import java.util.List;
import java.util.UUID;

/** The required skills of an offer, compared with the skills of the logged-in candidate. */
public record JobMatchResponse(UUID jobId, List<String> matched, List<String> missing) {
}
