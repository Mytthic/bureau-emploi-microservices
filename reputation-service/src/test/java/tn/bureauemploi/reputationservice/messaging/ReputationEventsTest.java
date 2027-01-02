package tn.bureauemploi.reputationservice.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.reputationservice.client.CandidateDirectory;
import tn.bureauemploi.reputationservice.client.CompanyDirectory;
import tn.bureauemploi.reputationservice.dto.ActionRequest;
import tn.bureauemploi.reputationservice.dto.AgentRequest;
import tn.bureauemploi.reputationservice.dto.ApproveRequest;
import tn.bureauemploi.reputationservice.dto.ComplaintRequestCreate;
import tn.bureauemploi.reputationservice.dto.DisputeRequest;
import tn.bureauemploi.reputationservice.dto.FollowUpRequest;
import tn.bureauemploi.reputationservice.dto.ModerationRequest;
import tn.bureauemploi.reputationservice.dto.RecommendationRequest;
import tn.bureauemploi.reputationservice.dto.RecruiterReplyRequest;
import tn.bureauemploi.reputationservice.dto.RejectRequest;
import tn.bureauemploi.reputationservice.dto.ResolveRequest;
import tn.bureauemploi.reputationservice.dto.ReviewModerationRequest;
import tn.bureauemploi.reputationservice.dto.ReviewRequest;
import tn.bureauemploi.reputationservice.enums.ComplaintType;
import tn.bureauemploi.reputationservice.enums.MediationActionType;
import tn.bureauemploi.reputationservice.enums.ModerationDecision;
import tn.bureauemploi.reputationservice.messaging.event.ReputationEvent;
import tn.bureauemploi.reputationservice.service.AgentService;
import tn.bureauemploi.reputationservice.service.ComplaintRequestService;
import tn.bureauemploi.reputationservice.service.ComplaintService;
import tn.bureauemploi.reputationservice.service.FollowUpService;
import tn.bureauemploi.reputationservice.service.RecommendationService;
import tn.bureauemploi.reputationservice.service.ReviewService;

/** Each decision announces the right event: user-service (MS0) turns it into a notification. */
@SpringBootTest
@RecordApplicationEvents
@Transactional
class ReputationEventsTest {

	@MockitoBean CompanyDirectory companies;
	@MockitoBean CandidateDirectory candidates;
	@Autowired ApplicationEvents events;
	@Autowired MessageConverter converter;
	@Autowired AgentService agents;
	@Autowired ReviewService reviews;
	@Autowired RecommendationService recommendations;
	@Autowired ComplaintRequestService requests;
	@Autowired ComplaintService complaints;
	@Autowired FollowUpService followUps;

	private final UUID ahmed = UUID.randomUUID();
	private final UUID sarah = UUID.randomUUID();
	private final UUID nadia = UUID.randomUUID();
	private UUID nadiaProfile;

	@BeforeEach
	void agent() {
		nadiaProfile = agents.createMyProfile(nadia, new AgentRequest("Nadia", "B", null)).id();
	}

	private List<ReputationEvent> sent() {
		return events.stream(ReputationEvent.class).toList();
	}

	private List<String> keys() {
		return sent().stream().map(ReputationEvent::routingKey).toList();
	}

	@Test
	void aReview() {
		UUID id = reviews.create(ahmed, "Ahmed", new ReviewRequest(sarah, 2, "12 hours a day")).id();
		var keep = new ReviewModerationRequest(ModerationDecision.APPROVE, true, "Contract checked");
		reviews.moderate(nadia, id, keep);
		reviews.reply(sarah, id, new RecruiterReplyRequest("We changed the schedule"));
		reviews.dispute(sarah, id, new DisputeRequest("False"));
		reviews.moderate(nadia, id, keep);
		assertThat(keys()).containsExactly("review.submitted", "review.published", "review.replied",
				"review.disputed", "review.kept");
		assertThat(sent().get(1).candidateId()).isEqualTo(ahmed);
		assertThat(sent().get(1).recruiterId()).isEqualTo(sarah);
	}

	@Test
	void aRecommendation() {
		UUID id = recommendations.create(sarah, "Sarah", true,
				new RecommendationRequest(ahmed, "Manager", "Very serious")).id();
		recommendations.moderate(nadia, id, new ModerationRequest(ModerationDecision.APPROVE, null));
		recommendations.dispute(ahmed, id, new DisputeRequest("Not true"));
		recommendations.moderate(nadia, id, new ModerationRequest(ModerationDecision.REJECT, "He is right"));
		assertThat(keys()).containsExactly("recommendation.submitted", "recommendation.approved",
				"recommendation.disputed", "recommendation.removed");
		assertThat(sent().get(1).candidateId()).isEqualTo(ahmed);
		assertThat(sent().get(1).authorId()).isEqualTo(sarah);
	}

	@Test
	void aRequestForHelp() {
		UUID first = requests.create(ahmed, new ComplaintRequestCreate(sarah, "Hours", "12h a day", null)).id();
		requests.review(nadia, first);
		requests.reject(nadia, first, new RejectRequest("Add the dates"));
		UUID second = requests.create(ahmed, new ComplaintRequestCreate(sarah, "Hours", "12h on Monday", null)).id();
		requests.review(nadia, second);
		UUID complaint = requests.approve(nadia, second, new ApproveRequest(ComplaintType.WORKING_HOURS)).id();
		complaints.addAction(nadia, complaint, new ActionRequest(MediationActionType.CONTACT_RECRUITER, "Call", null));
		complaints.resolve(nadia, complaint, new ResolveRequest("New schedule"));
		assertThat(keys()).containsExactly("complaint-request.taken", "complaint-request.rejected",
				"complaint-request.taken", "complaint.resolved");
		assertThat(sent()).allMatch(e -> e.candidateId().equals(ahmed));
	}

	@Test
	void aHireAndTheCasesGivenToAnotherAgent() {
		UUID leila = UUID.randomUUID();
		UUID leilaProfile = agents.createMyProfile(leila, new AgentRequest("Leila", "C", null)).id();
		agents.transfer(UUID.randomUUID(), nadiaProfile, leilaProfile);
		assertThat(keys()).isEmpty();   // nothing to give: no notification

		UUID id = followUps.create(nadia, new FollowUpRequest(UUID.randomUUID(), ahmed, sarah, null)).id();
		followUps.confirmHire(nadia, id, null);
		agents.transfer(UUID.randomUUID(), nadiaProfile, leilaProfile);
		assertThat(keys()).containsExactly("follow-up.confirmed", "agent.cases-received");
		assertThat(sent().get(1).agentId()).isEqualTo(leila);

		agents.setActive(nadiaProfile, false);
		agents.setActive(nadiaProfile, true);
		assertThat(keys()).endsWith("agent.deactivated", "agent.activated");
	}

	/** Only ids on RabbitMQ, and the routing key is not repeated in the message. */
	@Test
	void theMessageIsShort() {
		String json = new String(converter.toMessage(
				ReputationEvent.forCandidate("complaint-request.rejected", UUID.randomUUID(), ahmed),
				new MessageProperties()).getBody());
		assertThat(json).contains("\"eventType\":\"ComplaintRequestRejected\"", ahmed.toString())
				.doesNotContain("routingKey", "recruiterId", "null");
	}
}
