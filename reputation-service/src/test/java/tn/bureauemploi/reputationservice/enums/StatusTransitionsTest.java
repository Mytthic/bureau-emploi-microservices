package tn.bureauemploi.reputationservice.enums;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Unit tests of the allowed status moves (no Spring, no database: very fast). */
class StatusTransitionsTest {

	@Test
	void reviewTransitions() {
		assertThat(ReviewStatus.PENDING.canMoveTo(ReviewStatus.PUBLISHED)).isTrue();
		assertThat(ReviewStatus.PUBLISHED.canMoveTo(ReviewStatus.DISPUTED)).isTrue();
		assertThat(ReviewStatus.DISPUTED.canMoveTo(ReviewStatus.PUBLISHED)).isTrue();
		// a pending review can't be disputed, a rejected one can't come back
		assertThat(ReviewStatus.PENDING.canMoveTo(ReviewStatus.DISPUTED)).isFalse();
		assertThat(ReviewStatus.REJECTED.canMoveTo(ReviewStatus.PUBLISHED)).isFalse();
	}

	@Test
	void complaintRequestMustBeReviewedBeforeDecision() {
		assertThat(ComplaintRequestStatus.SUBMITTED.canMoveTo(ComplaintRequestStatus.APPROVED)).isFalse();
		assertThat(ComplaintRequestStatus.SUBMITTED.canMoveTo(ComplaintRequestStatus.UNDER_REVIEW)).isTrue();
		assertThat(ComplaintRequestStatus.UNDER_REVIEW.canMoveTo(ComplaintRequestStatus.REJECTED)).isTrue();
	}

	@Test
	void complaintCanOnlyCloseAfterMediation() {
		assertThat(ComplaintStatus.OPEN.canMoveTo(ComplaintStatus.RESOLVED)).isFalse();
		assertThat(ComplaintStatus.IN_MEDIATION.canMoveTo(ComplaintStatus.ESCALATED)).isTrue();
		assertThat(ComplaintStatus.RESOLVED.isClosed()).isTrue();
	}

	@Test
	void followUpNeedsConfirmationBeforeActive() {
		assertThat(FollowUpStatus.PENDING_CONFIRMATION.canMoveTo(FollowUpStatus.CLOSED)).isFalse();
		assertThat(FollowUpStatus.PENDING_CONFIRMATION.canMoveTo(FollowUpStatus.ACTIVE)).isTrue();
	}

	@Test
	void recommendationTransitions() {
		assertThat(RecommendationStatus.APPROVED.canMoveTo(RecommendationStatus.DISPUTED)).isTrue();
		assertThat(RecommendationStatus.PENDING.canMoveTo(RecommendationStatus.DISPUTED)).isFalse();
	}
}
