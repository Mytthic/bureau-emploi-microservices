package tn.bureauemploi.applicationservice.mapper;

import tn.bureauemploi.applicationservice.dto.EvaluationResponse;
import tn.bureauemploi.applicationservice.dto.InterviewResponse;
import tn.bureauemploi.applicationservice.entity.Application;
import tn.bureauemploi.applicationservice.entity.Interview;
import tn.bureauemploi.applicationservice.entity.InterviewEvaluation;

/** Converts Interview / InterviewEvaluation entities into DTOs. */
public final class InterviewMapper {

	private InterviewMapper() {
	}

	public static InterviewResponse toResponse(Interview i, boolean evaluated) {
		Application a = i.getApplication();
		return new InterviewResponse(
				i.getId(), a.getId(), a.getJobOfferId(), a.getCandidateUsername(), a.getCandidateName(),
				a.getStatus(), i.getScheduledAt(), i.getDurationMinutes(),
				i.getMode(), i.getStatus(), i.getMeetingLink(), i.getLocation(), i.getRescheduleReason(),
				i.getProposedAt(), i.getCancelledBy(), i.getRecruiterKeycloakId(), evaluated);
	}

	public static EvaluationResponse toResponse(InterviewEvaluation e) {
		return new EvaluationResponse(
				e.getId(), e.getInterview().getId(), e.getScore(), e.getFeedback(),
				e.getRecommendation(), e.getEvaluatorKeycloakId(), e.getEvaluatedAt());
	}
}
