package tn.bureauemploi.jobservice.dto;

import java.util.UUID;

public record RequiredSkillResponse(UUID id, String skillCode, String skillName, Integer requiredLevel, boolean mandatory) {
}
