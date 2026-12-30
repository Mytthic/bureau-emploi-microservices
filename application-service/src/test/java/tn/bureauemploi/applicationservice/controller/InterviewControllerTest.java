package tn.bureauemploi.applicationservice.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.jayway.jsonpath.JsonPath;

import tn.bureauemploi.applicationservice.entity.Interview;
import tn.bureauemploi.applicationservice.repository.ApplicationCvRepository;
import tn.bureauemploi.applicationservice.repository.ApplicationHistoryRepository;
import tn.bureauemploi.applicationservice.repository.ApplicationRepository;
import tn.bureauemploi.applicationservice.repository.InterviewEvaluationRepository;
import tn.bureauemploi.applicationservice.repository.InterviewRepository;
import tn.bureauemploi.applicationservice.repository.OutboxEventRepository;

/**
 * Step 4 tests: interviews (schedule, confirm, reschedule, cancel, complete) and evaluations.
 * Same static MS2 data as RecruiterApplicationControllerTest: SARAH_JOB belongs to SARAH.
 */
@SpringBootTest(properties = {
		"ms3.stub.job-offer-owners[aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa]=5a5a5a5a-0000-0000-0000-000000000001",
		"ms3.stub.closed-job-offers=cccccccc-cccc-cccc-cccc-cccccccccccc"
})
@AutoConfigureMockMvc
class InterviewControllerTest {

	private static final UUID SARAH_JOB = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
	private static final UUID SARAH = UUID.fromString("5a5a5a5a-0000-0000-0000-000000000001");
	private static final UUID OTHER_RECRUITER = UUID.randomUUID();
	private static final UUID AHMED = UUID.randomUUID();
	private static final UUID OTHER_CANDIDATE = UUID.randomUUID();

	@Autowired
	private MockMvc mvc;
	@Autowired
	private ApplicationRepository applicationRepository;
	@Autowired
	private ApplicationCvRepository cvRepository;
	@Autowired
	private ApplicationHistoryRepository historyRepository;
	@Autowired
	private InterviewRepository interviewRepository;
	@Autowired
	private InterviewEvaluationRepository evaluationRepository;

	@Autowired
	private OutboxEventRepository outbox;

	@BeforeEach
	void cleanDatabase() {
		evaluationRepository.deleteAll();
		interviewRepository.deleteAll();
		historyRepository.deleteAll();
		cvRepository.deleteAll();
		applicationRepository.deleteAll();
	}

	// ------------------------------------------------------------------ helpers

	private static RequestPostProcessor user(UUID id, String role) {
		return jwt().jwt(j -> j.subject(id.toString()).claim("preferred_username", "user"))
				.authorities(new SimpleGrantedAuthority("ROLE_" + role));
	}

	private static String inDays(int days) {
		return LocalDateTime.now().plusDays(days).truncatedTo(ChronoUnit.SECONDS).toString();
	}

	private static String scheduleBody(String when) {
		return "{\"scheduledAt\":\"" + when + "\",\"durationMinutes\":45,\"mode\":\"VIDEO\"}";
	}

	/** Ahmed applies to SARAH_JOB, Sarah moves the application to the given status. Returns the application id. */
	private String applicationIn(String... statuses) throws Exception {
		String json = mvc.perform(post("/api/applications").with(user(AHMED, "CANDIDAT"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"jobOfferId\":\"" + SARAH_JOB + "\",\"cvId\":\"" + UUID.randomUUID() + "\"}"))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		String id = JsonPath.read(json, "$.id");
		for (String s : statuses) {
			mvc.perform(patch("/api/applications/" + id + "/status").with(user(SARAH, "RECRUTEUR"))
							.contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"" + s + "\",\"comment\":\"A reason\"}"))
					.andExpect(status().isOk());
		}
		return id;
	}

	private ResultActions schedule(String applicationId, UUID recruiter) throws Exception {
		return mvc.perform(post("/api/applications/" + applicationId + "/interviews").with(user(recruiter, "RECRUTEUR"))
				.contentType(MediaType.APPLICATION_JSON).content(scheduleBody(inDays(3))));
	}

	/** Shortlisted application + a scheduled interview. Returns the interview id. */
	private String scheduledInterview() throws Exception {
		String appId = applicationIn("UNDER_REVIEW", "SHORTLISTED");
		String json = schedule(appId, SARAH).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return JsonPath.read(json, "$.id");
	}

	private ResultActions action(String interviewId, String action, UUID userId, String role) throws Exception {
		return mvc.perform(post("/api/interviews/" + interviewId + "/" + action).with(user(userId, role)));
	}

	private ResultActions evaluate(String interviewId, int score) throws Exception {
		return mvc.perform(post("/api/interviews/" + interviewId + "/evaluation").with(user(SARAH, "RECRUTEUR"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"score\":" + score + ",\"feedback\":\"Good\",\"recommendation\":\"RECOMMENDED\"}"));
	}

	/** Moves the interview one hour back in the database: it can only be completed after it has started. */
	private void startedAnHourAgo(String interviewId) {
		Interview interview = interviewRepository.findById(UUID.fromString(interviewId)).orElseThrow();
		interview.setScheduledAt(LocalDateTime.now().minusHours(1));
		interviewRepository.save(interview);
	}

	// ------------------------------------------------------------------ schedule

	@Test
	void scheduleOnShortlisted_createsInterview_andApplicationBecomesInterviewing() throws Exception {
		String appId = applicationIn("UNDER_REVIEW", "SHORTLISTED");
		schedule(appId, SARAH)
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("SCHEDULED"))
				.andExpect(jsonPath("$.mode").value("VIDEO"))
				.andExpect(jsonPath("$.applicationId").value(appId));

		mvc.perform(get("/api/applications/me").with(user(AHMED, "CANDIDAT")))
				.andExpect(jsonPath("$[0].status").value("INTERVIEWING"));
	}

	@Test
	void scheduleOnSubmittedApplication_returns409() throws Exception {
		String appId = applicationIn();
		schedule(appId, SARAH).andExpect(status().isConflict());
	}

	@Test
	void otherRecruiterCannotSchedule_returns403() throws Exception {
		String appId = applicationIn("UNDER_REVIEW", "SHORTLISTED");
		schedule(appId, OTHER_RECRUITER).andExpect(status().isForbidden());
	}

	@Test
	void scheduleInThePast_returns400() throws Exception {
		String appId = applicationIn("UNDER_REVIEW", "SHORTLISTED");
		mvc.perform(post("/api/applications/" + appId + "/interviews").with(user(SARAH, "RECRUTEUR"))
						.contentType(MediaType.APPLICATION_JSON).content(scheduleBody(inDays(-1))))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors.scheduledAt").value("scheduledAt must be in the future"));
	}

	// ------------------------------------------------------------------ confirm / reschedule / cancel / complete

	@Test
	void candidateConfirms_onlyOnce_andOnlyHisOwn() throws Exception {
		String id = scheduledInterview();
		action(id, "confirm", OTHER_CANDIDATE, "CANDIDAT").andExpect(status().isForbidden());
		action(id, "confirm", AHMED, "CANDIDAT").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CONFIRMED"));
		action(id, "confirm", AHMED, "CANDIDAT").andExpect(status().isConflict());
	}

	@Test
	void reschedule_putsBackToScheduled_andCandidateConfirmsAgain() throws Exception {
		String id = scheduledInterview();
		action(id, "confirm", AHMED, "CANDIDAT").andExpect(status().isOk());

		String newDate = inDays(7);
		mvc.perform(patch("/api/interviews/" + id + "/reschedule").with(user(SARAH, "RECRUTEUR"))
						.contentType(MediaType.APPLICATION_JSON).content("{\"scheduledAt\":\"" + newDate + "\",\"mode\":\"ON_SITE\",\"location\":\"12 rue de Tunis, Tunis\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("SCHEDULED"))
				.andExpect(jsonPath("$.mode").value("ON_SITE"))
				.andExpect(jsonPath("$.durationMinutes").value(45));

		action(id, "confirm", AHMED, "CANDIDAT").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CONFIRMED"));
	}

	/** user-service turns each event into a notification for the other person. */
	@Test
	void eachStepOfAnInterviewIsAnnounced() throws Exception {
		String id = scheduledInterview();
		action(id, "confirm", AHMED, "CANDIDAT").andExpect(status().isOk());
		action(id, "reschedule-request", AHMED, "CANDIDAT").andExpect(status().isOk());
		mvc.perform(patch("/api/interviews/" + id + "/reschedule").with(user(SARAH, "RECRUTEUR"))
				.contentType(MediaType.APPLICATION_JSON).content("{\"scheduledAt\":\"" + inDays(9) + "\"}"))
				.andExpect(status().isOk());
		action(id, "cancel", AHMED, "CANDIDAT").andExpect(status().isOk());

		var events = outbox.findByAggregateIdOrderByCreatedAtAsc(UUID.fromString(id));
		assertThat(events).extracting("routingKey").containsExactly("interview.scheduled", "interview.confirmed",
				"interview.reschedule-requested", "interview.rescheduled", "interview.cancelled");
		assertThat(events.get(2).getEventType()).isEqualTo("InterviewRescheduleRequested");
		String last = events.get(4).getPayload();
		assertThat((String) JsonPath.read(last, "$.cancelledBy")).isEqualTo("CANDIDATE");
		assertThat((String) JsonPath.read(last, "$.recruiterId")).isEqualTo(SARAH.toString());
		assertThat((String) JsonPath.read(last, "$.candidateId")).isEqualTo(AHMED.toString());
	}

	@Test
	void cancel_thenNothingElseIsPossible() throws Exception {
		String id = scheduledInterview();
		action(id, "cancel", SARAH, "RECRUTEUR").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
		action(id, "confirm", AHMED, "CANDIDAT").andExpect(status().isConflict());
		action(id, "complete", SARAH, "RECRUTEUR").andExpect(status().isConflict());
	}

	@Test
	void completeNeedsConfirmation() throws Exception {
		String id = scheduledInterview();
		action(id, "complete", SARAH, "RECRUTEUR").andExpect(status().isConflict());
		action(id, "confirm", AHMED, "CANDIDAT").andExpect(status().isOk());
		startedAnHourAgo(id);
		action(id, "complete", SARAH, "RECRUTEUR").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("COMPLETED"));
	}

	@Test
	void candidateCannotComplete_returns403_butCanCancel() throws Exception {
		String id = scheduledInterview();
		action(id, "complete", AHMED, "CANDIDAT").andExpect(status().isForbidden());
		action(id, "cancel", OTHER_CANDIDATE, "CANDIDAT").andExpect(status().isForbidden());
		action(id, "cancel", AHMED, "CANDIDAT").andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("CANCELLED"))
				.andExpect(jsonPath("$.cancelledBy").value("CANDIDATE"));
	}

	@Test
	void completeBeforeTheInterview_isRefused() throws Exception {
		String id = scheduledInterview();
		action(id, "confirm", AHMED, "CANDIDAT").andExpect(status().isOk());
		action(id, "complete", SARAH, "RECRUTEUR").andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value("This interview has not started yet."));
	}

	@Test
	void twoInterviewsAtTheSameTime_orTooFarAway_areRefused() throws Exception {
		String appId = applicationIn("UNDER_REVIEW", "SHORTLISTED");
		schedule(appId, SARAH).andExpect(status().isCreated());
		schedule(appId, SARAH).andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value("You already have an interview at that time."));
		mvc.perform(post("/api/applications/" + appId + "/interviews").with(user(SARAH, "RECRUTEUR"))
						.contentType(MediaType.APPLICATION_JSON).content(scheduleBody("2090-01-01T10:00:00")))
				.andExpect(status().isBadRequest());
	}

	@Test
	void anInterviewCanMoveInsideItsOwnTime() throws Exception {
		String id = scheduledInterview();
		String tenMinutesLater = LocalDateTime.now().plusDays(3).plusMinutes(10).truncatedTo(ChronoUnit.SECONDS).toString();
		mvc.perform(patch("/api/interviews/" + id + "/reschedule").with(user(SARAH, "RECRUTEUR"))
				.contentType(MediaType.APPLICATION_JSON).content(scheduleBody(tenMinutesLater))).andExpect(status().isOk());
	}

	@Test
	void myInterviews_forTheCandidateAndTheRecruiterOfTheInterview() throws Exception {
		String id = scheduledInterview();
		for (var me : List.of(user(AHMED, "CANDIDAT"), user(SARAH, "RECRUTEUR"))) {
			mvc.perform(get("/api/interviews/me").with(me)).andExpect(jsonPath("$", hasSize(1)))
					.andExpect(jsonPath("$[0].id").value(id))
					.andExpect(jsonPath("$[0].jobOfferId").value(SARAH_JOB.toString()))
					.andExpect(jsonPath("$[0].evaluated").value(false));
		}
		mvc.perform(get("/api/interviews/me").with(user(OTHER_CANDIDATE, "CANDIDAT"))).andExpect(jsonPath("$", hasSize(0)));
		mvc.perform(get("/api/interviews/me").with(user(OTHER_RECRUITER, "RECRUTEUR"))).andExpect(jsonPath("$", hasSize(0)));
		mvc.perform(get("/api/interviews/me").with(user(UUID.randomUUID(), "ADMIN"))).andExpect(status().isForbidden());
	}

	// ------------------------------------------------------------------ evaluation

	@Test
	void evaluation_onlyAfterCompletion_onlyOnce_andReadable() throws Exception {
		String id = scheduledInterview();
		evaluate(id, 80).andExpect(status().isConflict());   // not completed yet

		action(id, "confirm", AHMED, "CANDIDAT").andExpect(status().isOk());
		startedAnHourAgo(id);
		action(id, "complete", SARAH, "RECRUTEUR").andExpect(status().isOk());

		evaluate(id, 85).andExpect(status().isCreated())
				.andExpect(jsonPath("$.score").value(85))
				.andExpect(jsonPath("$.recommendation").value("RECOMMENDED"))
				.andExpect(jsonPath("$.evaluatorKeycloakId").value(SARAH.toString()));
		evaluate(id, 90).andExpect(status().isConflict());   // only one evaluation per interview

		mvc.perform(get("/api/interviews/" + id + "/evaluation").with(user(SARAH, "RECRUTEUR")))
				.andExpect(status().isOk()).andExpect(jsonPath("$.score").value(85));
		mvc.perform(get("/api/interviews/" + id + "/evaluation").with(user(AHMED, "CANDIDAT")))
				.andExpect(status().isForbidden());
	}

	@Test
	void scoreOutOfRange_returns400() throws Exception {
		String id = scheduledInterview();
		action(id, "confirm", AHMED, "CANDIDAT").andExpect(status().isOk());
		startedAnHourAgo(id);
		action(id, "complete", SARAH, "RECRUTEUR").andExpect(status().isOk());
		evaluate(id, 101).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors.score").value("score must be between 0 and 100"));
		evaluate(id, -1).andExpect(status().isBadRequest());
	}

	// ------------------------------------------------------------------ list + link with the application

	@Test
	void candidateAndRecruiterSeeInterviews_otherCandidateCannot() throws Exception {
		String appId = applicationIn("UNDER_REVIEW", "SHORTLISTED");
		schedule(appId, SARAH).andExpect(status().isCreated());

		mvc.perform(get("/api/applications/" + appId + "/interviews").with(user(AHMED, "CANDIDAT")))
				.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
		mvc.perform(get("/api/applications/" + appId + "/interviews").with(user(SARAH, "RECRUTEUR")))
				.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
		mvc.perform(get("/api/applications/" + appId + "/interviews").with(user(OTHER_CANDIDATE, "CANDIDAT")))
				.andExpect(status().isForbidden());
	}

	@Test
	void withdrawingTheApplication_cancelsPlannedInterviews() throws Exception {
		String appId = applicationIn("UNDER_REVIEW", "SHORTLISTED");
		schedule(appId, SARAH).andExpect(status().isCreated());

		mvc.perform(post("/api/applications/" + appId + "/withdraw").with(user(AHMED, "CANDIDAT")))
				.andExpect(status().isOk());

		mvc.perform(get("/api/applications/" + appId + "/interviews").with(user(AHMED, "CANDIDAT")))
				.andExpect(jsonPath("$[0].status").value("CANCELLED"));
	}

	@Test
	void unknownInterview_returns404() throws Exception {
		action(UUID.randomUUID().toString(), "confirm", AHMED, "CANDIDAT").andExpect(status().isNotFound());
	}
}
