package tn.bureauemploi.reputationservice.dto;

import jakarta.validation.constraints.Size;

/** Optional body with a note: { "notes": "Started on Monday, contract checked" } */
public record NotesRequest(@Size(max = 2000) String notes) {
}
