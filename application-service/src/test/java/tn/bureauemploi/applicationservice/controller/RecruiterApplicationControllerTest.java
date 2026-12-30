package tn.bureauemploi.applicationservice.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.jayway.jsonpath.JsonPath;

import tn.bureauemploi.applicationservice.repository.ApplicationCvRepository;
import tn.bureauemploi.applicationservice.repository.ApplicationHistoryRepository;
import tn.bureauemploi.applicationservice.repository.ApplicationRepository;
import tn.bureauemploi.applicationservice.repository.InterviewEvaluationRepository;
import tn.bureauemploi.applicationservice.repository.InterviewRepository;

/**
 * Step 3 tests: recruiter side (list by job offer, status changes, ownership of the offer).
 * MS2 is simulated with static data: SARAH_JOB belongs to SARAH, CLOSED_JOB is closed.
 */
@SpringBootTest(properties = {
		"ms3.stub.job-offer-owners[aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa]=5a5a5a5a-0000-0000-0000-000000000001",
		"ms3.stub.closed-job-offers=cccccccc-cccc-cccc-cccc-cccccccccccc"
})
@AutoConfigureMockMvc
class RecruiterApplicationControllerTest {

	private static final UUID SARAH_JOB = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
	private static final UUID CLOSED_JOB = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");
	private static final UUID SARAH = UUID.fromString("5a5a5a5a-0000-0000-0000-000000000001");
	private static final UUID OTHER_RECRUITER = UUID.randomUUID();
	private static final UUID AHMED = UUID.randomUUID();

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
		historyRepository.deleteAll();
		cvRepository.deleteAll();
		applicationRepository.deleteAll();
	}

	// ------------------------------------------------------------------ helpers

	private static RequestPostProcessor user(UUID id, String role) {
		return jwt().jwt(j -> j.subject(id.toString()).claim("preferred_username", "user"))
				.authorities(new SimpleGrantedAuthority("ROLE_" + role));
	}

	private String ahmedAppliesTo(UUID jobOfferId) throws Exception {
		String json = mvc.perform(post("/api/applications").with(user(AHMED, "CANDIDAT"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"jobOfferId\":\"" + jobOfferId + "\",\"cvId\":\"" + UUID.randomUUID() + "\"}"))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		return JsonPath.read(json, "$.id");
	}

	private ResultActions setStatus(String applicationId, UUID recruiter, String newStatus) throws Exception {
		return mvc.perform(patch("/api/applications/" + applicationId + "/status").with(user(recruiter, "RECRUTEUR"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"status\":\"" + newStatus + "\",\"comment\":\"step " + newStatus + "\"}"));
	}

	// ------------------------------------------------------------------ tests

	@Test
	void applyingToClosedOffer_returns409() throws Exception {
		mvc.perform(post("/api/applications").with(user(AHMED, "CANDIDAT"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"jobOfferId\":\"" + CLOSED_JOB + "\",\"cvId\":\"" + UUID.randomUUID() + "\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value("This job offer is not open for applications."));
	}

	@Test
	void ownerRecruiterSeesApplicationsOfHerOffer() throws Exception {
		ahmedAppliesTo(SARAH_JOB);
		mvc.perform(get("/api/applications/job/" + SARAH_JOB).with(user(SARAH, "RECRUTEUR")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)));
	}

	@Test
	void otherRecruiterCannotSeeOrChangeApplications_returns403() throws Exception {
		String id = ahmedAppliesTo(SARAH_JOB);
		mvc.perform(get("/api/applications/job/" + SARAH_JOB).with(user(OTHER_RECRUITER, "RECRUTEUR")))
				.andExpect(status().isForbidden());
		setStatus(id, OTHER_RECRUITER, "UNDER_REVIEW").andExpect(status().isForbidden());
		mvc.perform(get("/api/applications/" + id + "/history").with(user(OTHER_RECRUITER, "RECRUTEUR")))
				.andExpect(status().isForbidden());
	}

	@Test
	void candidateCannotListApplicationsOfAnOffer_returns403() throws Exception {
		mvc.perform(get("/api/applications/job/" + SARAH_JOB).with(user(AHMED, "CANDIDAT")))
				.andExpect(status().isForbidden());
	}

	@Test
	void fullPipeline_submittedToAccepted_thenFinal() throws Exception {
		String id = ahmedAppliesTo(SARAH_JOB);

		setStatus(id, SARAH, "UNDER_REVIEW").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UNDER_REVIEW"));
		setStatus(id, SARAH, "SHORTLISTED").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SHORTLISTED"));
		setStatus(id, SARAH, "INTERVIEWING").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("INTERVIEWING"));
		setStatus(id, SARAH, "ACCEPTED").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACCEPTED"));

		// the recruiter can read the history: SUBMITTED + 4 changes
		mvc.perform(get("/api/applications/" + id + "/history").with(user(SARAH, "RECRUTEUR")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(5)))
				.andExpect(jsonPath("$[4].newStatus").value("ACCEPTED"))
				.andExpect(jsonPath("$[4].changedBy").value(SARAH.toString()));

		// ACCEPTED is final
		setStatus(id, SARAH, "REJECTED").andExpect(status().isConflict());
		mvc.perform(post("/api/applications/" + id + "/withdraw").with(user(AHMED, "CANDIDAT")))
				.andExpect(status().isConflict());
	}

	@Test
	void skippingAStep_returns409() throws Exception {
		String id = ahmedAppliesTo(SARAH_JOB);
		setStatus(id, SARAH, "SHORTLISTED")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value("Status change not allowed: SUBMITTED -> SHORTLISTED"));
	}

	@Test
	void rejectIsPossibleFromSubmitted_andIsFinal() throws Exception {
		String id = ahmedAppliesTo(SARAH_JOB);
		setStatus(id, SARAH, "REJECTED").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("REJECTED"));
		mvc.perform(post("/api/applications/" + id + "/withdraw").with(user(AHMED, "CANDIDAT")))
				.andExpect(status().isConflict());
	}

	@Test
	void recruiterCannotSetWithdrawnOrSubmitted_returns400() throws Exception {
		String id = ahmedAppliesTo(SARAH_JOB);
		setStatus(id, SARAH, "WITHDRAWN").andExpect(status().isBadRequest());
		setStatus(id, SARAH, "SUBMITTED").andExpect(status().isBadRequest());
	}

	@Test
	void unknownStatusValue_returns400() throws Exception {
		String id = ahmedAppliesTo(SARAH_JOB);
		setStatus(id, SARAH, "HIRED").andExpect(status().isBadRequest());
	}

	@Test
	void adminCanListButCannotDecide() throws Exception {
		String id = ahmedAppliesTo(SARAH_JOB);
		mvc.perform(get("/api/applications/job/" + SARAH_JOB).with(user(UUID.randomUUID(), "ADMIN")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)));
		mvc.perform(patch("/api/applications/" + id + "/status").with(user(UUID.randomUUID(), "ADMIN"))
						.contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"UNDER_REVIEW\"}"))
				.andExpect(status().isForbidden());
	}

	@Test
	void refusingNeedsAReason() throws Exception {
		String id = ahmedAppliesTo(SARAH_JOB);
		mvc.perform(patch("/api/applications/" + id + "/status").with(user(SARAH, "RECRUTEUR"))
						.contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"REJECTED\",\"comment\":\" \"}"))
				.andExpect(status().isBadRequest());
	}
}
