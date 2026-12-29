package tn.bureauemploi.applicationservice.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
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
 * CV sent as a PDF (upload, checks, download, replace, delete) and the interview options:
 * on-site with a location, reschedule asked by the candidate.
 * Static MS2 data: SARAH_JOB belongs to SARAH.
 */
@SpringBootTest(properties = {
		"ms3.stub.job-offer-owners[aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa]=5a5a5a5a-0000-0000-0000-000000000001",
		"ms3.stub.closed-job-offers=cccccccc-cccc-cccc-cccc-cccccccccccc"
})
@AutoConfigureMockMvc
class CvAndInterviewOptionsTest {

	private static final UUID SARAH_JOB = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
	private static final UUID SARAH = UUID.fromString("5a5a5a5a-0000-0000-0000-000000000001");
	private static final UUID OTHER_RECRUITER = UUID.randomUUID();
	private static final UUID AHMED = UUID.randomUUID();
	private static final UUID OTHER_CANDIDATE = UUID.randomUUID();
	private static final UUID ADMIN = UUID.randomUUID();

	private static final byte[] PDF = "%PDF-1.4\n1 0 obj << >> endobj\ntrailer << >>\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);
	private static final byte[] PDF_V2 = "%PDF-1.7\n% second version\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);

	@Autowired private MockMvc mvc;
	@Autowired private ApplicationRepository applicationRepository;
	@Autowired private ApplicationHistoryRepository historyRepository;
	@Autowired private InterviewRepository interviewRepository;
	@Autowired private InterviewEvaluationRepository evaluationRepository;
	@Autowired private ApplicationCvRepository cvRepository;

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

	private static MockMultipartFile cv(String name, byte[] data) {
		return new MockMultipartFile("cv", name, "application/pdf", data);
	}

	private ResultActions applyWithCv(UUID candidate, MockMultipartFile file) throws Exception {
		return mvc.perform(multipart("/api/applications").file(file)
				.param("jobOfferId", SARAH_JOB.toString())
				.param("coverLetter", "Hello")
				.with(user(candidate, "CANDIDAT")));
	}

	private String appliedWithCv() throws Exception {
		String json = applyWithCv(AHMED, cv("Ahmed CV.pdf", PDF)).andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		return JsonPath.read(json, "$.id");
	}

	private void move(String appId, String... statuses) throws Exception {
		for (String s : statuses) {
			mvc.perform(patch("/api/applications/" + appId + "/status").with(user(SARAH, "RECRUTEUR"))
							.contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"" + s + "\"}"))
					.andExpect(status().isOk());
		}
	}

	private static String inDays(int days) {
		return LocalDateTime.now().plusDays(days).truncatedTo(ChronoUnit.SECONDS).toString();
	}

	private ResultActions schedule(String appId, String body) throws Exception {
		return mvc.perform(post("/api/applications/" + appId + "/interviews").with(user(SARAH, "RECRUTEUR"))
				.contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private String scheduledVideoInterview() throws Exception {
		String appId = appliedWithCv();
		move(appId, "UNDER_REVIEW", "SHORTLISTED");
		String json = schedule(appId, "{\"scheduledAt\":\"" + inDays(3) + "\",\"durationMinutes\":45,\"mode\":\"VIDEO\"}")
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		return JsonPath.read(json, "$.id");
	}

	// ------------------------------------------------------------------ CV as a PDF

	@Test
	void applyWithAPdf_storesItAsTheFrozenCv() throws Exception {
		applyWithCv(AHMED, cv("Ahmed CV.pdf", PDF))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.cvFileName").value("Ahmed CV.pdf"))
				.andExpect(jsonPath("$.submittedCvRef", startsWith("ms3-cv:")))
				.andExpect(jsonPath("$.coverLetter").value("Hello"));
		assertThat(cvRepository.count()).isEqualTo(1);
	}

	@Test
	void theCvCanBeDownloadedByCandidateRecruiterAndAdmin_only() throws Exception {
		String id = appliedWithCv();
		mvc.perform(get("/api/applications/" + id + "/cv").with(user(AHMED, "CANDIDAT")))
				.andExpect(status().isOk())
				.andExpect(content().contentType(MediaType.APPLICATION_PDF))
				.andExpect(header().string("Content-Disposition", startsWith("inline")))
				.andExpect(content().bytes(PDF));
		mvc.perform(get("/api/applications/" + id + "/cv").with(user(SARAH, "RECRUTEUR"))).andExpect(status().isOk());
		mvc.perform(get("/api/applications/" + id + "/cv").with(user(ADMIN, "ADMIN"))).andExpect(status().isOk());
		mvc.perform(get("/api/applications/" + id + "/cv").with(user(OTHER_CANDIDATE, "CANDIDAT"))).andExpect(status().isForbidden());
		mvc.perform(get("/api/applications/" + id + "/cv").with(user(OTHER_RECRUITER, "RECRUTEUR"))).andExpect(status().isForbidden());
	}

	@Test
	void aFileThatIsNotAPdf_orNoFile_isRefused() throws Exception {
		applyWithCv(AHMED, new MockMultipartFile("cv", "cv.pdf", "application/pdf", "hello, I am not a PDF".getBytes()))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("The CV must be a PDF file."));
		mvc.perform(multipart("/api/applications").param("jobOfferId", SARAH_JOB.toString()).with(user(AHMED, "CANDIDAT")))
				.andExpect(status().isBadRequest());
		mvc.perform(multipart("/api/applications").file(cv("cv.pdf", PDF)).with(user(AHMED, "CANDIDAT")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("The field 'jobOfferId' is required"));
		assertThat(applicationRepository.count()).isZero();
	}

	@Test
	void replacingTheCv_changesTheFrozenReference() throws Exception {
		String id = appliedWithCv();
		String before = JsonPath.read(mvc.perform(get("/api/applications/" + id).with(user(AHMED, "CANDIDAT")))
				.andReturn().getResponse().getContentAsString(), "$.submittedCvRef");

		mvc.perform(multipart(HttpMethod.PUT, "/api/applications/" + id).file(cv("New CV.pdf", PDF_V2))
						.param("coverLetter", "Better letter").with(user(AHMED, "CANDIDAT")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.cvFileName").value("New CV.pdf"))
				.andExpect(jsonPath("$.coverLetter").value("Better letter"));

		String after = JsonPath.read(mvc.perform(get("/api/applications/" + id).with(user(AHMED, "CANDIDAT")))
				.andReturn().getResponse().getContentAsString(), "$.submittedCvRef");
		assertThat(after).isNotEqualTo(before);
		mvc.perform(get("/api/applications/" + id + "/cv").with(user(AHMED, "CANDIDAT"))).andExpect(content().bytes(PDF_V2));
		assertThat(cvRepository.count()).isEqualTo(1);
	}

	@Test
	void deletingTheApplication_deletesTheCv() throws Exception {
		String id = appliedWithCv();
		mvc.perform(delete("/api/applications/" + id).with(user(AHMED, "CANDIDAT"))).andExpect(status().isNoContent());
		assertThat(cvRepository.count()).isZero();
	}

	// ------------------------------------------------------------------ on-site interviews

	@Test
	void onSiteInterview_needsALocation_andHasNoMeetingLink() throws Exception {
		String appId = appliedWithCv();
		move(appId, "UNDER_REVIEW", "SHORTLISTED");
		schedule(appId, "{\"scheduledAt\":\"" + inDays(2) + "\",\"durationMinutes\":60,\"mode\":\"ON_SITE\"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("The location is required for an on-site interview."));
		schedule(appId, "{\"scheduledAt\":\"" + inDays(2) + "\",\"durationMinutes\":60,\"mode\":\"ON_SITE\","
				+ "\"location\":\"Les Berges du Lac, Tunis\"}")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.location").value("Les Berges du Lac, Tunis"))
				.andExpect(jsonPath("$.meetingLink").doesNotExist());
	}

	// ------------------------------------------------------------------ reschedule asked by the candidate

	@Test
	void candidateAsksForAnotherDate_thenTheRecruiterReschedules() throws Exception {
		String interviewId = scheduledVideoInterview();
		String proposed = inDays(9);

		mvc.perform(post("/api/interviews/" + interviewId + "/reschedule-request").with(user(OTHER_CANDIDATE, "CANDIDAT"))
				.contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isForbidden());

		mvc.perform(post("/api/interviews/" + interviewId + "/reschedule-request").with(user(AHMED, "CANDIDAT"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"reason\":\"I have an exam\",\"proposedAt\":\"" + proposed + "\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("RESCHEDULE_REQUESTED"))
				.andExpect(jsonPath("$.rescheduleReason").value("I have an exam"));

		// cannot be confirmed while a new date is asked
		mvc.perform(post("/api/interviews/" + interviewId + "/confirm").with(user(AHMED, "CANDIDAT")))
				.andExpect(status().isConflict());

		mvc.perform(patch("/api/interviews/" + interviewId + "/reschedule").with(user(SARAH, "RECRUTEUR"))
						.contentType(MediaType.APPLICATION_JSON).content("{\"scheduledAt\":\"" + proposed + "\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("SCHEDULED"))
				.andExpect(jsonPath("$.rescheduleReason").doesNotExist())
				.andExpect(jsonPath("$.meetingLink", startsWith("https://meet.jit.si/")));

		mvc.perform(post("/api/interviews/" + interviewId + "/confirm").with(user(AHMED, "CANDIDAT")))
				.andExpect(status().isOk());
	}

	@Test
	void candidateCanCancel_evenAfterAskingForAnotherDate() throws Exception {
		String interviewId = scheduledVideoInterview();
		mvc.perform(post("/api/interviews/" + interviewId + "/reschedule-request").with(user(AHMED, "CANDIDAT")))
				.andExpect(status().isOk());
		mvc.perform(post("/api/interviews/" + interviewId + "/cancel").with(user(AHMED, "CANDIDAT")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("CANCELLED"))
				.andExpect(jsonPath("$.cancelledBy").value("CANDIDATE"));
		mvc.perform(post("/api/interviews/" + interviewId + "/reschedule-request").with(user(AHMED, "CANDIDAT")))
				.andExpect(status().isConflict());
	}
}
