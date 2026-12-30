package tn.bureauemploi.reputationservice.dto;

import java.util.UUID;

/** The average of the visible reviews of one company, shown on its job offers. */
public record CompanyRating(UUID recruiterId, Double average, Long reviews) {
}
