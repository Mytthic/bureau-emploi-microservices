package tn.bureauemploi.applicationservice.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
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

import tn.bureauemploi.applicationservice.repository.ApplicationCvRepository;
import tn.bureauemploi.applicationservice.repository.ApplicationHistoryRepository;
import tn.bureauemploi.applicationservice.repository.ApplicationRepository;
import tn.bureauemploi.applicationservice.repository.InterviewEvaluationRepository;
import tn.bureauemploi.applicationservice.repository.InterviewRepository;
import tn.bureauemploi.applicationservice.repository.OutboxEventRepository;

/**
 * Admin warnings (the recruiter no longer sees the application, the candidate corrects or deletes it),
 * the recruiter's list of received applications, and the meeting link of video interviews.
 * Static MS2 data: SARAH_JOB belongs to SARAH; any other offer is accepted for every recruiter.
 */
@SpringBootTest(properties = {
		"ms3.stub.job-offer-owners[aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa]=5a5a5a5a-0000-0000-0000-000000000001",
		"ms3.stub.closed-job-offers=cccccccc-cccc-cccc-cccc-cccccccccccc"
})
@AutoConfigureMockMvc
class WarningAndReceivedTest {

	private static final UUID SARAH_JOB = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
	private static final UUID SARAH = UUID.fromString("5a5a5a5a-0000-0000-0000-000000000001");
	private static final UUID OTHER_RECRUITER = UUID.randomUUID();
	private static final UUID AHMED = UUID.randomUUID();
	private static final UUID OTHER_CANDIDATE = UUID.randomUUID();
	private static final UUID ADMIN = UUID.randomUUID();

	@Autowired private MockMvc mvc;
	@Autowired private ApplicationRepository applicationRepository;
	@Autowired
	private ApplicationCvRepository cvRepository;
	@Autowired private ApplicationHistoryRepository historyRepository;
	@Autowired private InterviewRepository interviewRepository;
	@Autowired private InterviewEvaluationRepository evaluationRepository;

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

	private String apply(UUID candidate, UUID jobOffer) throws Exception {
		String json = mvc.perform(post("/api/applications").with(user(candidate, "CANDIDAT"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"jobOfferId\":\"" + jobOffer + "\",\"cvId\":\"" + UUID.randomUUID() + "\"}"))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return JsonPath.read(json, "$.id");
	}

	private void move(String appId, String... statuses) throws Exception {
		for (String s : statuses) {
			mvc.perform(patch("/api/applications/" + appId + "/status").with(user(SARAH, "RECRUTEUR"))
							.contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"" + s + "\",\"comment\":\"A reason\"}"))
					.andExpect(status().isOk());
		}
	}

	private ResultActions warn(String appId, UUID by, String role, String reason) throws Exception {
		return mvc.perform(post("/api/applications/" + appId + "/warning").with(user(by, role))
				.contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"" + reason + "\"}"));
	}

	private ResultActions schedule(String appId, String body) throws Exception {
		return mvc.perform(post("/api/applications/" + appId + "/interviews").with(user(SARAH, "RECRUTEUR"))
				.contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private static String inDays(int days) {
		return LocalDateTime.now().plusDays(days).truncatedTo(ChronoUnit.SECONDS).toString();
	}

	// ------------------------------------------------------------------ warnings

	@Test
	void warnedApplication_isHiddenFromTheRecruiter_butVisibleToCandidateAndAdmin() throws Exception {
		String id = apply(AHMED, SARAH_JOB);
		warn(id, ADMIN, "ADMIN", "Offensive cover letter").andExpect(status().isOk())
				.andExpect(jsonPath("$.warned").value(true))
				.andExpect(jsonPath("$.warningReason").value("Offensive cover letter"));
		assertThat(outbox.findByAggregateIdOrderByCreatedAtAsc(UUID.fromString(id))).extracting("routingKey")
				.containsExactly("application.submitted", "application.warned");   // the candidate gets a notification

		// recruiter: not in the lists, and 404 on the application itself
		mvc.perform(get("/api/applications/received").with(user(SARAH, "RECRUTEUR"))).andExpect(jsonPath("$", hasSize(0)));
		mvc.perform(get("/api/applications/job/" + SARAH_JOB).with(user(SARAH, "RECRUTEUR"))).andExpect(jsonPath("$", hasSize(0)));
		mvc.perform(get("/api/applications/" + id).with(user(SARAH, "RECRUTEUR"))).andExpect(status().isNotFound());
		mvc.perform(get("/api/applications/" + id + "/history").with(user(SARAH, "RECRUTEUR"))).andExpect(status().isNotFound());
		mvc.perform(patch("/api/applications/" + id + "/status").with(user(SARAH, "RECRUTEUR"))
				.contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"UNDER_REVIEW\"}")).andExpect(status().isNotFound());

		// candidate and admin still see it, with the reason
		mvc.perform(get("/api/applications/me").with(user(AHMED, "CANDIDAT")))
				.andExpect(jsonPath("$[0].warned").value(true))
				.andExpect(jsonPath("$[0].warningReason").value("Offensive cover letter"));
		mvc.perform(get("/api/applications/" + id).with(user(ADMIN, "ADMIN"))).andExpect(status().isOk());
		mvc.perform(get("/api/applications/job/" + SARAH_JOB).with(user(ADMIN, "ADMIN"))).andExpect(jsonPath("$", hasSize(1)));
	}

	@Test
	void candidateEditingAWarnedApplication_liftsTheWarning_evenAfterReview() throws Exception {
		String id = apply(AHMED, SARAH_JOB);
		move(id, "UNDER_REVIEW");
		warn(id, ADMIN, "ADMIN", "Wrong CV").andExpect(status().isOk());

		mvc.perform(put("/api/applications/" + id).with(user(AHMED, "CANDIDAT")).contentType(MediaType.APPLICATION_JSON)
						.content("{\"cvId\":\"" + UUID.randomUUID() + "\",\"coverLetter\":\"Corrected\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.warned").value(false))
				.andExpect(jsonPath("$.warningReason").doesNotExist())
				.andExpect(jsonPath("$.status").value("UNDER_REVIEW"));

		// the recruiter sees it again
		mvc.perform(get("/api/applications/" + id).with(user(SARAH, "RECRUTEUR"))).andExpect(status().isOk());

		// without a warning, editing after review is refused again
		mvc.perform(put("/api/applications/" + id).with(user(AHMED, "CANDIDAT")).contentType(MediaType.APPLICATION_JSON)
				.content("{\"cvId\":\"" + UUID.randomUUID() + "\"}")).andExpect(status().isConflict());
	}

	@Test
	void candidateCanDeleteAWarnedApplication() throws Exception {
		String id = apply(AHMED, SARAH_JOB);
		warn(id, ADMIN, "ADMIN", "Duplicate").andExpect(status().isOk());
		mvc.perform(delete("/api/applications/" + id).with(user(AHMED, "CANDIDAT"))).andExpect(status().isNoContent());
		mvc.perform(get("/api/applications/" + id).with(user(ADMIN, "ADMIN"))).andExpect(status().isNotFound());
	}

	@Test
	void adminCanLiftTheWarning() throws Exception {
		String id = apply(AHMED, SARAH_JOB);
		warn(id, ADMIN, "ADMIN", "Check").andExpect(status().isOk());
		mvc.perform(delete("/api/applications/" + id + "/warning").with(user(ADMIN, "ADMIN")))
				.andExpect(status().isOk()).andExpect(jsonPath("$.warned").value(false));
		mvc.perform(get("/api/applications/" + id).with(user(SARAH, "RECRUTEUR"))).andExpect(status().isOk());
	}

	@Test
	void warningRules_onlyAdmin_reasonRequired_notOnFinalApplication() throws Exception {
		String id = apply(AHMED, SARAH_JOB);
		warn(id, SARAH, "RECRUTEUR", "x").andExpect(status().isForbidden());
		warn(id, AHMED, "CANDIDAT", "x").andExpect(status().isForbidden());
		warn(id, ADMIN, "ADMIN", " ").andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors.reason").value("reason is required"));

		move(id, "REJECTED");
		warn(id, ADMIN, "ADMIN", "Too late").andExpect(status().isConflict());
	}

	// ------------------------------------------------------------------ received list (recruiter)

	@Test
	void received_listsAllTheApplicationsOnHerOffers_exceptTheWarnedOnes() throws Exception {
		String pending = apply(AHMED, SARAH_JOB);
		String accepted = apply(OTHER_CANDIDATE, SARAH_JOB);
		move(accepted, "UNDER_REVIEW", "SHORTLISTED", "INTERVIEWING", "ACCEPTED");
		String rejected = apply(UUID.randomUUID(), SARAH_JOB);
		move(rejected, "REJECTED");
		String warned = apply(UUID.randomUUID(), SARAH_JOB);
		warn(warned, ADMIN, "ADMIN", "Spam").andExpect(status().isOk());

		mvc.perform(get("/api/applications/received").with(user(SARAH, "RECRUTEUR")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(3)));

		// another recruiter does not get Sarah's offer
		mvc.perform(get("/api/applications/received").with(user(OTHER_RECRUITER, "RECRUTEUR")))
				.andExpect(jsonPath("$", hasSize(0)));
		mvc.perform(get("/api/applications/received").with(user(AHMED, "CANDIDAT"))).andExpect(status().isForbidden());
		assertPending(pending);
	}

	private void assertPending(String id) throws Exception {
		mvc.perform(get("/api/applications/" + id).with(user(SARAH, "RECRUTEUR")))
				.andExpect(jsonPath("$.status").value("SUBMITTED"));
	}

	// ------------------------------------------------------------------ meeting links

	@Test
	void videoInterview_getsAJitsiLink_orTheRecruitersOwnLink() throws Exception {
		String id = apply(AHMED, SARAH_JOB);
		move(id, "UNDER_REVIEW", "SHORTLISTED");

		schedule(id, "{\"scheduledAt\":\"" + inDays(2) + "\",\"durationMinutes\":30,\"mode\":\"VIDEO\"}")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.meetingLink", startsWith("https://meet.jit.si/BureauEmploi-")));

		schedule(id, "{\"scheduledAt\":\"" + inDays(3) + "\",\"durationMinutes\":30,\"mode\":\"VIDEO\","
				+ "\"meetingLink\":\"https://meet.google.com/abc-defg-hij\"}")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.meetingLink").value("https://meet.google.com/abc-defg-hij"));

		schedule(id, "{\"scheduledAt\":\"" + inDays(4) + "\",\"durationMinutes\":30,\"mode\":\"PHONE\"}")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.meetingLink").doesNotExist());
	}

	@Test
	void meetingLinkMustBeHttps() throws Exception {
		String id = apply(AHMED, SARAH_JOB);
		move(id, "UNDER_REVIEW", "SHORTLISTED");
		schedule(id, "{\"scheduledAt\":\"" + inDays(2) + "\",\"durationMinutes\":30,\"mode\":\"VIDEO\","
				+ "\"meetingLink\":\"http://not-secure.example\"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors.meetingLink").value("meetingLink must be an https:// link"));
	}

	@Test
	void reschedulingToVideo_createsALink_andToPhone_removesIt() throws Exception {
		String id = apply(AHMED, SARAH_JOB);
		move(id, "UNDER_REVIEW", "SHORTLISTED");
		String json = schedule(id, "{\"scheduledAt\":\"" + inDays(2) + "\",\"durationMinutes\":30,\"mode\":\"PHONE\"}")
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		String interviewId = JsonPath.read(json, "$.id");

		mvc.perform(patch("/api/interviews/" + interviewId + "/reschedule").with(user(SARAH, "RECRUTEUR"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"scheduledAt\":\"" + inDays(5) + "\",\"mode\":\"VIDEO\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.meetingLink", startsWith("https://meet.jit.si/")));

		mvc.perform(patch("/api/interviews/" + interviewId + "/reschedule").with(user(SARAH, "RECRUTEUR"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"scheduledAt\":\"" + inDays(6) + "\",\"mode\":\"PHONE\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.meetingLink").doesNotExist());
	}
}
