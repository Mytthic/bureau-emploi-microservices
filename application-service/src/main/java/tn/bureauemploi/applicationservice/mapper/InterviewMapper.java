package tn.bureauemploi.applicationservice.mapper;

import tn.bureauemploi.applicationservice.dto.EvaluationResponse;
import tn.bureauemploi.applicationservice.dto.InterviewResponse;
import tn.bureauemploi.applicationservice.entity.Interview;
import tn.bureauemploi.applicationservice.entity.InterviewEvaluation;

/** Converts Interview / InterviewEvaluation entities into DTOs. */
public final class InterviewMapper {

	private InterviewMapper() {
	}

	public static InterviewResponse toResponse(Interview i) {
		return new InterviewResponse(
				i.getId(), i.getApplication().getId(), i.getScheduledAt(), i.getDurationMinutes(),
				i.getMode(), i.getStatus(), i.getMeetingLink(), i.getLocation(), i.getRescheduleReason(),
				i.getProposedAt(), i.getCancelledBy(), i.getRecruiterKeycloakId());
	}

	public static EvaluationResponse toResponse(InterviewEvaluation e) {
		return new EvaluationResponse(
				e.getId(), e.getInterview().getId(), e.getScore(), e.getFeedback(),
				e.getRecommendation(), e.getEvaluatorKeycloakId(), e.getEvaluatedAt());
	}
}
