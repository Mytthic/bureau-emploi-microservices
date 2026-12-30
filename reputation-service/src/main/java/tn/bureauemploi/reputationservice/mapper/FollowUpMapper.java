package tn.bureauemploi.reputationservice.mapper;

import tn.bureauemploi.reputationservice.dto.FollowUpResponse;
import tn.bureauemploi.reputationservice.dto.MyFollowUpResponse;
import tn.bureauemploi.reputationservice.entity.EmploymentFollowUp;

/** Converts EmploymentFollowUp into its DTO. */
public final class FollowUpMapper {

	private FollowUpMapper() {
	}

	public static FollowUpResponse toResponse(EmploymentFollowUp f) {
		return new FollowUpResponse(f.getId(), f.getApplicationId(), f.getCandidateId(), f.getRecruiterId(),
				f.getStatus(), f.getHireConfirmedAt(), f.getNotes(),
				f.getAgent() == null ? null : f.getAgent().getId(), AgentMapper.nameOf(f.getAgent()),
				f.getCreatedAt());
	}

	/** For the candidate. */
	public static MyFollowUpResponse toMine(EmploymentFollowUp f, boolean reviewed) {
		return new MyFollowUpResponse(f.getId(), f.getRecruiterId(), f.getStatus(), f.getHireConfirmedAt(),
				AgentMapper.nameOf(f.getAgent()), f.getCreatedAt(), reviewed);
	}
}
