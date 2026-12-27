package tn.bureauemploi.applicationservice.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

import tn.bureauemploi.applicationservice.repository.ApplicationCvRepository;
import tn.bureauemploi.applicationservice.repository.ApplicationHistoryRepository;
import tn.bureauemploi.applicationservice.repository.ApplicationRepository;
import tn.bureauemploi.applicationservice.repository.InterviewEvaluationRepository;
import tn.bureauemploi.applicationservice.repository.InterviewRepository;

/**
 * Step 2 tests: candidate side of /api/applications.
 * Runs the whole service (H2 database + real security) with fake Keycloak tokens: no Keycloak needed.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ApplicationControllerTest {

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

	@BeforeEach
	void cleanDatabase() {
		evaluationRepository.deleteAll();   // children first (foreign keys)
		interviewRepository.deleteAll();
		historyRepository.deleteAll();     // history first (foreign key to applications)
		cvRepository.deleteAll();
		applicationRepository.deleteAll();
	}

	// ------------------------------------------------------------------ fake tokens

	private static RequestPostProcessor tokenWithRole(UUID userId, String role) {
		return jwt().jwt(j -> j.subject(userId.toString()).claim("preferred_username", "user"))
				.authorities(new SimpleGrantedAuthority("ROLE_" + role));
	}

	private static RequestPostProcessor candidate(UUID userId) {
		return tokenWithRole(userId, "CANDIDAT");
	}

	private static String body(UUID jobOfferId, UUID cvId) {
		return "{\"jobOfferId\":\"" + jobOfferId + "\",\"cvId\":\"" + cvId + "\",\"coverLetter\":\"Hello\"}";
	}

	/** Submits an application as {@code candidateId} and returns its id. */
	private String apply(UUID candidateId, UUID jobOfferId) throws Exception {
		String json = mvc.perform(post("/api/applications").with(candidate(candidateId))
						.contentType(MediaType.APPLICATION_JSON).content(body(jobOfferId, UUID.randomUUID())))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		return JsonPath.read(json, "$.id");
	}

	// ------------------------------------------------------------------ tests

	@Test
	void candidateCanApply_statusIsSubmitted() throws Exception {
		UUID job = UUID.randomUUID();
		mvc.perform(post("/api/applications").with(candidate(AHMED))
						.contentType(MediaType.APPLICATION_JSON).content(body(job, UUID.randomUUID())))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("SUBMITTED"))
				.andExpect(jsonPath("$.candidateId").value(AHMED.toString()))
				.andExpect(jsonPath("$.jobOfferId").value(job.toString()))
				.andExpect(jsonPath("$.submittedCvRef").isNotEmpty());
	}

	@Test
	void candidateNameIsCopiedFromTheToken() throws Exception {
		var token = jwt().jwt(j -> j.subject(AHMED.toString()).claim("preferred_username", "ahmed")
						.claim("given_name", "Ahmed").claim("family_name", "Candidat"))
				.authorities(new SimpleGrantedAuthority("ROLE_CANDIDAT"));
		mvc.perform(post("/api/applications").with(token)
						.contentType(MediaType.APPLICATION_JSON).content(body(UUID.randomUUID(), UUID.randomUUID())))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.candidateUsername").value("ahmed"))
				.andExpect(jsonPath("$.candidateName").value("Ahmed Candidat"));
	}

	@Test
	void withoutNameInTheToken_theUsernameIsUsed() throws Exception {
		mvc.perform(post("/api/applications").with(candidate(AHMED))
						.contentType(MediaType.APPLICATION_JSON).content(body(UUID.randomUUID(), UUID.randomUUID())))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.candidateUsername").value("user"))
				.andExpect(jsonPath("$.candidateName").value("user"));
	}

	@Test
	void applyingTwiceToSameOffer_returns409() throws Exception {
		UUID job = UUID.randomUUID();
		apply(AHMED, job);
		mvc.perform(post("/api/applications").with(candidate(AHMED))
						.contentType(MediaType.APPLICATION_JSON).content(body(job, UUID.randomUUID())))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value("You have already applied to this job offer."));
	}

	@Test
	void missingJobOfferId_returns400WithFieldError() throws Exception {
		mvc.perform(post("/api/applications").with(candidate(AHMED))
						.contentType(MediaType.APPLICATION_JSON).content("{\"cvId\":\"" + UUID.randomUUID() + "\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors.jobOfferId").value("jobOfferId is required"));
	}

	@Test
	void noToken_returns401() throws Exception {
		mvc.perform(post("/api/applications")
						.contentType(MediaType.APPLICATION_JSON).content(body(UUID.randomUUID(), UUID.randomUUID())))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void recruiterCannotApply_returns403() throws Exception {
		mvc.perform(post("/api/applications").with(tokenWithRole(UUID.randomUUID(), "RECRUTEUR"))
						.contentType(MediaType.APPLICATION_JSON).content(body(UUID.randomUUID(), UUID.randomUUID())))
				.andExpect(status().isForbidden());
	}

	@Test
	void myApplications_returnsOnlyMine() throws Exception {
		apply(AHMED, UUID.randomUUID());
		apply(AHMED, UUID.randomUUID());
		apply(OTHER_CANDIDATE, UUID.randomUUID());

		mvc.perform(get("/api/applications/me").with(candidate(AHMED)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(2)));
	}

	@Test
	void withdraw_thenHistoryHasTwoLines_thenSecondWithdrawIs409() throws Exception {
		String id = apply(AHMED, UUID.randomUUID());

		mvc.perform(post("/api/applications/" + id + "/withdraw").with(candidate(AHMED))
						.contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"I found another job\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("WITHDRAWN"));

		mvc.perform(get("/api/applications/" + id + "/history").with(candidate(AHMED)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(2)))
				.andExpect(jsonPath("$[0].newStatus").value("SUBMITTED"))
				.andExpect(jsonPath("$[1].oldStatus").value("SUBMITTED"))
				.andExpect(jsonPath("$[1].newStatus").value("WITHDRAWN"))
				.andExpect(jsonPath("$[1].comment").value("I found another job"));

		// WITHDRAWN is final: cannot withdraw again
		mvc.perform(post("/api/applications/" + id + "/withdraw").with(candidate(AHMED)))
				.andExpect(status().isConflict());
	}

	@Test
	void cannotWithdrawOrSeeSomeoneElsesApplication_returns403() throws Exception {
		String id = apply(AHMED, UUID.randomUUID());

		mvc.perform(post("/api/applications/" + id + "/withdraw").with(candidate(OTHER_CANDIDATE)))
				.andExpect(status().isForbidden());
		mvc.perform(get("/api/applications/" + id + "/history").with(candidate(OTHER_CANDIDATE)))
				.andExpect(status().isForbidden());
	}

	@Test
	void adminCanSeeHistory() throws Exception {
		String id = apply(AHMED, UUID.randomUUID());
		mvc.perform(get("/api/applications/" + id + "/history").with(tokenWithRole(UUID.randomUUID(), "ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)));
	}

	@Test
	void unknownApplication_returns404() throws Exception {
		mvc.perform(post("/api/applications/" + UUID.randomUUID() + "/withdraw").with(candidate(AHMED)))
				.andExpect(status().isNotFound());
	}
}
