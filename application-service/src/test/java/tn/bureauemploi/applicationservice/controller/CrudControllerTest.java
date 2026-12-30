package tn.bureauemploi.applicationservice.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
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
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.jayway.jsonpath.JsonPath;

import tn.bureauemploi.applicationservice.entity.Interview;
import tn.bureauemploi.applicationservice.entity.OutboxEvent;
import tn.bureauemploi.applicationservice.messaging.UserListener;
import tn.bureauemploi.applicationservice.repository.ApplicationCvRepository;
import tn.bureauemploi.applicationservice.repository.ApplicationHistoryRepository;
import tn.bureauemploi.applicationservice.repository.ApplicationRepository;
import tn.bureauemploi.applicationservice.repository.InterviewEvaluationRepository;
import tn.bureauemploi.applicationservice.repository.InterviewRepository;
import tn.bureauemploi.applicationservice.repository.OutboxEventRepository;

/**
 * Complete CRUD: read one / read all (ADMIN), update and delete by the candidate,
 * read one interview, update an evaluation.
 * Same static MS2 data as the recruiter tests: SARAH_JOB belongs to SARAH.
 */
@SpringBootTest(properties = {
		"ms3.stub.job-offer-owners[aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa]=5a5a5a5a-0000-0000-0000-000000000001",
		"ms3.stub.closed-job-offers=cccccccc-cccc-cccc-cccc-cccccccccccc"
})
@AutoConfigureMockMvc
class CrudControllerTest {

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
	@Autowired private OutboxEventRepository outboxRepository;
	@Autowired private UserListener userListener;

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

	private String apply(UUID candidate) throws Exception {
		String json = mvc.perform(post("/api/applications").with(user(candidate, "CANDIDAT"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"jobOfferId\":\"" + SARAH_JOB + "\",\"cvId\":\"" + UUID.randomUUID()
								+ "\",\"coverLetter\":\"First letter\"}"))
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

	/** Moves the interview one hour back in the database: it can only be completed after it has started. */
	private void startedAnHourAgo(String interviewId) {
		Interview interview = interviewRepository.findById(UUID.fromString(interviewId)).orElseThrow();
		interview.setScheduledAt(LocalDateTime.now().minusHours(1));
		interviewRepository.save(interview);
	}

	/** Application of Ahmed with a completed and evaluated interview. Returns {applicationId, interviewId}. */
	private String[] evaluatedInterview() throws Exception {
		String appId = apply(AHMED);
		move(appId, "UNDER_REVIEW", "SHORTLISTED");
		String when = LocalDateTime.now().plusDays(3).truncatedTo(ChronoUnit.SECONDS).toString();
		String json = mvc.perform(post("/api/applications/" + appId + "/interviews").with(user(SARAH, "RECRUTEUR"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"scheduledAt\":\"" + when + "\",\"durationMinutes\":30,\"mode\":\"PHONE\"}"))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		String interviewId = JsonPath.read(json, "$.id");
		mvc.perform(post("/api/interviews/" + interviewId + "/confirm").with(user(AHMED, "CANDIDAT"))).andExpect(status().isOk());
		startedAnHourAgo(interviewId);
		mvc.perform(post("/api/interviews/" + interviewId + "/complete").with(user(SARAH, "RECRUTEUR"))).andExpect(status().isOk());
		mvc.perform(post("/api/interviews/" + interviewId + "/evaluation").with(user(SARAH, "RECRUTEUR"))
						.contentType(MediaType.APPLICATION_JSON).content("{\"score\":60,\"recommendation\":\"NEUTRAL\"}"))
				.andExpect(status().isCreated());
		return new String[] {appId, interviewId};
	}

	// ------------------------------------------------------------------ READ one

	@Test
	void readOne_allowedForOwnerRecruiterAndAdmin_only() throws Exception {
		String id = apply(AHMED);
		mvc.perform(get("/api/applications/" + id).with(user(AHMED, "CANDIDAT")))
				.andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id))
				.andExpect(jsonPath("$.coverLetter").value("First letter"));
		mvc.perform(get("/api/applications/" + id).with(user(SARAH, "RECRUTEUR"))).andExpect(status().isOk());
		mvc.perform(get("/api/applications/" + id).with(user(ADMIN, "ADMIN"))).andExpect(status().isOk());
		mvc.perform(get("/api/applications/" + id).with(user(OTHER_CANDIDATE, "CANDIDAT"))).andExpect(status().isForbidden());
		mvc.perform(get("/api/applications/" + id).with(user(OTHER_RECRUITER, "RECRUTEUR"))).andExpect(status().isForbidden());
		mvc.perform(get("/api/applications/" + UUID.randomUUID()).with(user(ADMIN, "ADMIN"))).andExpect(status().isNotFound());
	}

	// ------------------------------------------------------------------ READ all

	@Test
	void readAll_isForAdmin_withOptionalStatusFilter() throws Exception {
		apply(AHMED);
		String second = apply(OTHER_CANDIDATE);
		move(second, "UNDER_REVIEW");

		mvc.perform(get("/api/applications").with(user(ADMIN, "ADMIN")))
				.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)));
		mvc.perform(get("/api/applications").param("status", "UNDER_REVIEW").with(user(ADMIN, "ADMIN")))
				.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].id").value(second));
		mvc.perform(get("/api/applications").param("status", "FOO").with(user(ADMIN, "ADMIN")))
				.andExpect(status().isBadRequest());
		mvc.perform(get("/api/applications").with(user(AHMED, "CANDIDAT"))).andExpect(status().isForbidden());
		mvc.perform(get("/api/applications").with(user(SARAH, "RECRUTEUR"))).andExpect(status().isForbidden());
	}

	// ------------------------------------------------------------------ UPDATE

	@Test
	void update_ownerCanChangeCvAndLetter_whileSubmitted() throws Exception {
		String id = apply(AHMED);
		mvc.perform(put("/api/applications/" + id).with(user(AHMED, "CANDIDAT"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"cvId\":\"" + UUID.randomUUID() + "\",\"coverLetter\":\"Better letter\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.cvFileName").value("dossier-cv.pdf"))
				.andExpect(jsonPath("$.coverLetter").value("Better letter"))
				.andExpect(jsonPath("$.status").value("SUBMITTED"));
	}

	@Test
	void update_refusedForOthers_afterReview_andWhenInvalid() throws Exception {
		String id = apply(AHMED);
		String body = "{\"cvId\":\"" + UUID.randomUUID() + "\",\"coverLetter\":\"x\"}";

		mvc.perform(put("/api/applications/" + id).with(user(OTHER_CANDIDATE, "CANDIDAT"))
				.contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isForbidden());
		mvc.perform(put("/api/applications/" + id).with(user(AHMED, "CANDIDAT"))
						.contentType(MediaType.APPLICATION_JSON).content("{\"coverLetter\":\"no cv\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors.cvId").value("cvId is required"));

		move(id, "UNDER_REVIEW");
		mvc.perform(put("/api/applications/" + id).with(user(AHMED, "CANDIDAT"))
				.contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isConflict());
	}

	// ------------------------------------------------------------------ DELETE (by the candidate)

	@Test
	void delete_byCandidate_removesEverything_andPublishesAnEvent() throws Exception {
		UUID appId = UUID.fromString(apply(AHMED));

		mvc.perform(delete("/api/applications/" + appId).with(user(AHMED, "CANDIDAT"))).andExpect(status().isNoContent());

		// it disappears for everybody
		mvc.perform(get("/api/applications/" + appId).with(user(ADMIN, "ADMIN"))).andExpect(status().isNotFound());
		mvc.perform(get("/api/applications/me").with(user(AHMED, "CANDIDAT"))).andExpect(jsonPath("$", hasSize(0)));
		mvc.perform(get("/api/applications").with(user(ADMIN, "ADMIN"))).andExpect(jsonPath("$", hasSize(0)));
		assertThat(historyRepository.count()).isZero();
		assertThat(interviewRepository.count()).isZero();
		assertThat(evaluationRepository.count()).isZero();
		assertThat(outboxRepository.findByAggregateIdOrderByCreatedAtAsc(appId))
				.extracting(OutboxEvent::getEventType).last().isEqualTo("ApplicationDeleted");
	}

	@Test
	void delete_refusedForAdminRecruiterOtherCandidate_andOnceOpened() throws Exception {
		String id = apply(AHMED);
		mvc.perform(delete("/api/applications/" + id).with(user(ADMIN, "ADMIN"))).andExpect(status().isForbidden());
		mvc.perform(delete("/api/applications/" + id).with(user(SARAH, "RECRUTEUR"))).andExpect(status().isForbidden());
		mvc.perform(delete("/api/applications/" + id).with(user(OTHER_CANDIDATE, "CANDIDAT"))).andExpect(status().isForbidden());
		mvc.perform(delete("/api/applications/" + UUID.randomUUID()).with(user(AHMED, "CANDIDAT"))).andExpect(status().isNotFound());

		move(id, "UNDER_REVIEW", "SHORTLISTED", "INTERVIEWING", "ACCEPTED");
		mvc.perform(delete("/api/applications/" + id).with(user(AHMED, "CANDIDAT")))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value("The recruiter has already opened this application: you can only withdraw it."));
		assertThat(applicationRepository.count()).isEqualTo(1);
	}

	@Test
	void aRefusedCandidate_cannotDeleteTheRefusal_norApplyAgain() throws Exception {
		String id = apply(AHMED);
		move(id, "REJECTED");
		mvc.perform(delete("/api/applications/" + id).with(user(AHMED, "CANDIDAT"))).andExpect(status().isConflict());
		mvc.perform(post("/api/applications").with(user(AHMED, "CANDIDAT")).contentType(MediaType.APPLICATION_JSON)
				.content("{\"jobOfferId\":\"" + SARAH_JOB + "\",\"cvId\":\"" + UUID.randomUUID() + "\"}"))
				.andExpect(status().isConflict());
	}

	// ------------------------------------------------------------------ account of the candidate (events of MS0)

	@Test
	void candidateRenamed_theRecruiterSeesTheNewName() throws Exception {
		String id = apply(AHMED);
		userListener.onUserUpdated(new UserListener.UserEvent(AHMED, "ahmed", "Ahmed", "Trabelsi"));
		mvc.perform(get("/api/applications/" + id).with(user(SARAH, "RECRUTEUR")))
				.andExpect(jsonPath("$.candidateName").value("Ahmed Trabelsi"));
	}

	@Test
	void accountDeleted_erasesTheApplicationsOfThisCandidateOnly() throws Exception {
		evaluatedInterview();
		String other = apply(OTHER_CANDIDATE);
		userListener.onUserDeleted(new UserListener.UserEvent(AHMED, null, null, null));
		assertThat(applicationRepository.findAll()).extracting(a -> a.getId().toString()).containsExactly(other);
		assertThat(interviewRepository.count()).isZero();
		assertThat(evaluationRepository.count()).isZero();
	}

	// ------------------------------------------------------------------ interviews / evaluations

	@Test
	void readOneInterview_forCandidateAndRecruiter_notForOthers() throws Exception {
		String interviewId = evaluatedInterview()[1];
		mvc.perform(get("/api/interviews/" + interviewId).with(user(AHMED, "CANDIDAT")))
				.andExpect(status().isOk()).andExpect(jsonPath("$.status").value("COMPLETED"))
				.andExpect(jsonPath("$.evaluated").value(true));
		mvc.perform(get("/api/interviews/" + interviewId).with(user(SARAH, "RECRUTEUR"))).andExpect(status().isOk());
		mvc.perform(get("/api/interviews/" + interviewId).with(user(OTHER_CANDIDATE, "CANDIDAT"))).andExpect(status().isForbidden());
	}

	@Test
	void updateEvaluation_beforeDecision_thenFrozenAfterDecision() throws Exception {
		String[] ids = evaluatedInterview();
		String url = "/api/interviews/" + ids[1] + "/evaluation";

		mvc.perform(put(url).with(user(SARAH, "RECRUTEUR")).contentType(MediaType.APPLICATION_JSON)
						.content("{\"score\":75,\"feedback\":\"Second opinion\",\"recommendation\":\"RECOMMENDED\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.score").value(75))
				.andExpect(jsonPath("$.recommendation").value("RECOMMENDED"));
		mvc.perform(put(url).with(user(OTHER_RECRUITER, "RECRUTEUR")).contentType(MediaType.APPLICATION_JSON)
				.content("{\"score\":10,\"recommendation\":\"NEUTRAL\"}")).andExpect(status().isForbidden());

		move(ids[0], "ACCEPTED");
		mvc.perform(put(url).with(user(SARAH, "RECRUTEUR")).contentType(MediaType.APPLICATION_JSON)
				.content("{\"score\":90,\"recommendation\":\"RECOMMENDED\"}")).andExpect(status().isConflict());
	}
}
