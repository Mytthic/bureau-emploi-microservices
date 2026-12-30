package tn.bureauemploi.reputationservice.messaging.event;

import java.time.LocalDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Something that a person must know: a decision on a request, a review, a recommendation...
 * user-service (MS0) turns it into a notification. The list of the routing keys is in EVENTS.md.
 *
 * Confidential: only ids, never a text or a name. The empty ids are left out.
 * candidateId, recruiterId, authorId and agentId are Keycloak ids; subjectId = the request, the review...
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ReputationEvent(
		@JsonIgnore String routingKey,
		UUID eventId,
		String eventType,
		int version,
		UUID subjectId,
		UUID candidateId,
		UUID recruiterId,
		UUID authorId,
		UUID agentId,
		LocalDateTime occurredAt) {

	/** For the agents: something new is waiting. */
	public static ReputationEvent waiting(String routingKey, UUID subjectId) {
		return of(routingKey, subjectId, null, null, null, null);
	}

	public static ReputationEvent forCandidate(String routingKey, UUID subjectId, UUID candidateId) {
		return of(routingKey, subjectId, candidateId, null, null, null);
	}

	/** candidateId = the author of the review, recruiterId = the company. */
	public static ReputationEvent review(String routingKey, UUID reviewId, UUID candidateId, UUID recruiterId) {
		return of(routingKey, reviewId, candidateId, recruiterId, null, null);
	}

	/** candidateId = the person recommended, authorId = who wrote it. */
	public static ReputationEvent recommendation(String routingKey, UUID id, UUID candidateId, UUID authorId) {
		return of(routingKey, id, candidateId, null, authorId, null);
	}

	public static ReputationEvent forAgent(String routingKey, UUID agentId) {
		return of(routingKey, null, null, null, null, agentId);
	}

	private static ReputationEvent of(String routingKey, UUID subjectId, UUID candidateId, UUID recruiterId,
			UUID authorId, UUID agentId) {
		return new ReputationEvent(routingKey, UUID.randomUUID(), typeOf(routingKey), 1, subjectId, candidateId,
				recruiterId, authorId, agentId, LocalDateTime.now());
	}

	/** "complaint-request.rejected" -> "ComplaintRequestRejected" */
	private static String typeOf(String routingKey) {
		StringBuilder type = new StringBuilder();
		for (String word : routingKey.split("[.-]")) {
			type.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
		}
		return type.toString();
	}
}
