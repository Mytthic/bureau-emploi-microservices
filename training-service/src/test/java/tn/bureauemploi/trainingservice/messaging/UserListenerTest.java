package tn.bureauemploi.trainingservice.messaging;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.beans.factory.annotation.Autowired;

import tn.bureauemploi.trainingservice.ApiTest;

/** The listener is called directly: no RabbitMQ needed. */
class UserListenerTest extends ApiTest {

	@Autowired
	UserListener listener;

	@Test
	void theNewNameOfATrainerAndOfACandidateIsCopied() throws Exception {
		String session = openSession(5);
		expect(post("/api/sessions/" + session + "/enrollments", ahmed), 201);
		listener.onUserUpdated(updated(mohamed, "Mohamed", "Trabelsi", true));
		listener.onUserUpdated(updated(ahmed, "Ahmed", "Mansour", true));

		get("/api/trainers/me", mohamed).andExpect(jsonPath("$.lastName").value("Trabelsi"));
		get("/api/sessions/" + session + "/enrollments", mohamed)
				.andExpect(jsonPath("$[0].candidateName").value("Ahmed Mansour"));
	}

	@Test
	void theTrainingsOfABlockedTrainerLeaveTheCatalogueAndComeBack() throws Exception {
		String session = openSession(5);
		String training = "/api/trainings/" + trainingOf(session);
		listener.onUserUpdated(updated(mohamed, "Mohamed", "Ben Ali", false));
		expect(get(training, null), 404);
		expect(post("/api/sessions/" + session + "/enrollments", ahmed), 409);

		listener.onUserUpdated(updated(mohamed, "Mohamed", "Ben Ali", true));
		expect(get(training, null), 200);
	}

	@Test
	void aDeletedCandidateFreesTheSeat() throws Exception {
		String session = openSession(1);
		expect(post("/api/sessions/" + session + "/enrollments", ahmed), 201);
		listener.onUserDeleted(deleted(ahmed));
		listener.onUserDeleted(deleted(ahmed));   // same event twice
		expect(post("/api/sessions/" + session + "/enrollments", User.of("Ali", "CANDIDAT")), 201);
	}

	@Test
	void theSessionsOfADeletedTrainerAreCancelled() throws Exception {
		String session = openSession(5);
		String training = trainingOf(session);
		expect(post("/api/sessions/" + session + "/enrollments", ahmed), 201);
		listener.onUserDeleted(deleted(mohamed));

		get("/api/enrollments/me", ahmed).andExpect(jsonPath("$[0].status").value("CANCELLED"));
		get("/api/sessions/" + session, admin).andExpect(jsonPath("$.status").value("CANCELLED"));
		get("/api/trainings/" + training, admin).andExpect(jsonPath("$.status").value("ARCHIVED"));
	}

	@Test
	void unknownUsersAreIgnoredAndIncompleteMessagesAreRefused() {
		listener.onUserUpdated(updated(ahmed, "Ahmed", "Nobody", true));
		listener.onUserDeleted(deleted(ahmed));
		assertThatThrownBy(() -> listener.onUserUpdated(message("{}")))
				.isInstanceOf(AmqpRejectAndDontRequeueException.class);
		assertThatThrownBy(() -> listener.onUserUpdated(message("{\"userId\":\"" + UUID.randomUUID() + "\"}")))
				.isInstanceOf(AmqpRejectAndDontRequeueException.class);
		assertThatThrownBy(() -> listener.onUserDeleted(message("not json")))
				.isInstanceOf(AmqpRejectAndDontRequeueException.class);
	}

	private String trainingOf(String session) throws Exception {
		return com.jayway.jsonpath.JsonPath.read(
				get("/api/sessions/" + session, admin).andReturn().getResponse().getContentAsString(), "$.trainingId");
	}

	private static Message updated(User user, String firstName, String lastName, boolean enabled) {
		return message("""
				{"userId":"%s","username":"x","email":"x@y.tn","firstName":"%s","lastName":"%s","role":"%s","enabled":%s}"""
				.formatted(user.id(), firstName, lastName, user.role(), enabled));
	}

	private static Message deleted(User user) {
		return message("{\"userId\":\"" + user.id() + "\"}");
	}

	private static Message message(String json) {
		return new Message(json.getBytes());
	}
}
