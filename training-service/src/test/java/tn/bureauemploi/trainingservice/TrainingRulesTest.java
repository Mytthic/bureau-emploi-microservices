package tn.bureauemploi.trainingservice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.jayway.jsonpath.JsonPath;

import tn.bureauemploi.trainingservice.client.MissingSkills;

/** Drafts, refusals, changes, dates, meeting link and recommendations. */
class TrainingRulesTest extends ApiTest {

	private static final String LINK = "https://meet.example.com/abc";
	private final LocalDate today = LocalDate.now();
	private final User ali = User.of("Ali", "CANDIDAT");

	@MockitoBean
	MissingSkills missingSkills;

	@Test
	void theAdminRefusesWithAReasonAndTheTrainerSubmitsAgain() throws Exception {
		expect(post("/api/trainers/me", mohamed, TRAINER), 201);
		String training = submitted(TRAINING);
		String url = "/api/trainings/" + training;
		expect(post(url + "/reject", admin, "{\"reason\":\" \"}"), 400);
		expect(post(url + "/reject", mohamed, "{\"reason\":\"No\"}"), 403);
		expect(post(url + "/reject", admin, "{\"reason\":\"Add the program\"}"), 200);
		get(url, mohamed).andExpect(jsonPath("$.status").value("DRAFT"))
				.andExpect(jsonPath("$.rejectionReason").value("Add the program"));
		String all = get("/api/trainings/all", admin).andReturn().getResponse().getContentAsString();
		assertThat(all).doesNotContain(training);   // the drafts are only for the trainer

		call(HttpMethod.PUT, url, mohamed, TRAINING).andExpect(jsonPath("$.status").value("DRAFT"));
		post(url + "/submit", mohamed).andExpect(jsonPath("$.rejectionReason").value(nullValue()));
		expect(post(url + "/submit", mohamed), 409);
	}

	@Test
	void anEditedPublishedTrainingWaitsForTheAdminThenComesBackAlone() throws Exception {
		String training = publishedTraining();
		String url = "/api/trainings/" + training;
		String session = created(post(url + "/sessions", mohamed, session(5)));
		expect(post("/api/sessions/" + session + "/enrollments", ahmed), 201);

		call(HttpMethod.PUT, url, mohamed, TRAINING).andExpect(jsonPath("$.status").value("SUBMITTED"));
		expect(get(url, null), 404);
		expect(get(url, ali), 404);
		expect(get(url, ahmed), 200);   // enrolled: the page still opens
		expect(post("/api/sessions/" + session + "/enrollments", ali), 404);
		post(url + "/approve", admin).andExpect(jsonPath("$.status").value("PUBLISHED"));
		expect(get(url, null), 200);
	}

	@Test
	void theMeetingLinkIsPrivate() throws Exception {
		String training = publishedTraining();
		String url = "/api/trainings/" + training + "/sessions";
		expect(post(url, mohamed, online(today, "javascript:alert(1)")), 400);
		String session = created(post(url, mohamed, online(today, LINK)));
		String enrollment = created(post("/api/sessions/" + session + "/enrollments", ahmed)
				.andExpect(jsonPath("$.meetingLink").value(LINK)));

		get(url, null).andExpect(jsonPath("$[0].meetingLink").value(nullValue()));
		get(url, ali).andExpect(jsonPath("$[0].meetingLink").value(nullValue()));
		get("/api/sessions/" + session, ali).andExpect(jsonPath("$.meetingLink").value(nullValue()));
		get("/api/sessions/" + session, admin).andExpect(jsonPath("$.meetingLink").value(LINK));
		get("/api/sessions/mine", mohamed).andExpect(jsonPath("$[0].meetingLink").value(LINK));
		post("/api/enrollments/" + enrollment + "/cancel", ahmed)
				.andExpect(jsonPath("$.meetingLink").value(nullValue()));
	}

	@Test
	void anOnlineSessionStartsOnlyWithALink() throws Exception {
		String session = created(post("/api/trainings/" + publishedTraining() + "/sessions", mohamed, online(today, "")));
		String url = "/api/sessions/" + session;
		expect(post(url + "/start", mohamed), 409);
		call(HttpMethod.PUT, url, mohamed, online(today, LINK)).andExpect(jsonPath("$.meetingLink").value(LINK));
		expect(post(url + "/start", mohamed), 200);
		// After the start: the link can change, not the dates
		expect(call(HttpMethod.PUT, url, mohamed, online(today, LINK + "2")), 200);
		expect(call(HttpMethod.PUT, url, mohamed, online(today.plusDays(1), LINK)), 409);
	}

	@Test
	void aSessionCanChangeBeforeTheStart() throws Exception {
		String training = publishedTraining();
		String sessions = "/api/trainings/" + training + "/sessions";
		String url = "/api/sessions/" + created(post(sessions, mohamed, session(2, today.plusDays(1), today.plusDays(3))));
		expect(post(url + "/enrollments", ahmed), 201);
		expect(post(url + "/enrollments", ali), 201);
		expect(call(HttpMethod.PUT, url, mohamed, session(1, today.plusDays(1), today.plusDays(3))), 409);
		call(HttpMethod.PUT, url, mohamed, session(4, today.plusDays(2), today.plusDays(4)))
				.andExpect(jsonPath("$.seatsLeft").value(2))
				.andExpect(jsonPath("$.startDate").value(today.plusDays(2).toString()));
		expect(call(HttpMethod.PUT, url, User.of("Other", "FORMATEUR"), session(4)), 409);
		expect(post(url + "/cancel", mohamed), 200);
		expect(call(HttpMethod.PUT, url, mohamed, session(4)), 409);
	}

	@Test
	void nobodyIsInTwoSessionsOnTheSameDay() throws Exception {
		String url = "/api/trainings/" + publishedTraining() + "/sessions";
		String first = created(post(url, mohamed, session(5, today.plusDays(1), today.plusDays(3))));
		post(url, mohamed, session(5, today.plusDays(3), today.plusDays(6)))
				.andExpect(jsonPath("$.message").value(containsString("already runs")));
		String second = created(post(url, mohamed, session(5, today.plusDays(4), today.plusDays(6))));
		expect(call(HttpMethod.PUT, "/api/sessions/" + second, mohamed,
				session(5, today.plusDays(2), today.plusDays(6))), 409);

		// The same dates, with another trainer: the candidate cannot follow both
		User other = User.of("Other", "FORMATEUR");
		expect(post("/api/trainers/me", other, TRAINER), 201);
		String training = created(post("/api/trainings", other, TRAINING));
		expect(post("/api/trainings/" + training + "/submit", other), 200);
		expect(post("/api/trainings/" + training + "/approve", admin), 200);
		expect(post("/api/trainings/" + training + "/publish", other), 200);
		String same = created(post("/api/trainings/" + training + "/sessions", other,
				session(5, today.plusDays(2), today.plusDays(2))));
		expect(post("/api/sessions/" + first + "/enrollments", ahmed), 201);
		post("/api/sessions/" + same + "/enrollments", ahmed)
				.andExpect(jsonPath("$.message").value(containsString("already follow")));
		expect(post("/api/sessions/" + second + "/enrollments", ahmed), 201);
	}

	@Test
	void aCandidatePassesOnTheLastDayAndNotBefore() throws Exception {
		String url = "/api/sessions/" + created(post("/api/trainings/" + publishedTraining() + "/sessions", mohamed,
				session(5, today, today.plusDays(4))));
		String enrollment = created(post(url + "/enrollments", ahmed));
		expect(post(url + "/start", mohamed), 200);
		progress(enrollment, 100);
		patch("/api/enrollments/" + enrollment + "/result", mohamed, "{\"finalResult\":\"PASSED\"}")
				.andExpect(jsonPath("$.message").value(containsString("last day")));
		expect(patch("/api/enrollments/" + enrollment + "/result", mohamed, "{\"finalResult\":\"FAILED\"}"), 200);
	}

	@Test
	void aCategoryIsWrittenInOneWayOnly() throws Exception {
		expect(post("/api/trainers/me", mohamed, TRAINER), 201);
		post("/api/trainings", mohamed, TRAINING.replace("IT", "information technology"))
				.andExpect(jsonPath("$.category").value("Information Technology"));
		post("/api/trainings", mohamed, TRAINING)   // "IT"
				.andExpect(jsonPath("$.category").value("Information Technology"));
	}

	@Test
	void theTrainingsForYouTeachTheMissingSkills() throws Exception {
		String training = publishedTraining();   // title "Spring Boot"
		String second = submitted("""
				{"title":"Containers","description":"Images","category":"Cloud","durationHours":10,
				 "skills":["Docker","docker","Kubernetes"]}""");
		get("/api/trainings/" + second, mohamed)
				.andExpect(jsonPath("$.skills").value(containsInAnyOrder("Docker", "Kubernetes")));
		expect(post("/api/trainings/" + second + "/approve", admin), 200);
		expect(post("/api/trainings/" + second + "/publish", mohamed), 200);

		when(missingSkills.ofTheCandidate())
				.thenReturn(List.of(List.of("DOCKER", "Cobol"), List.of("docker"), List.of(), List.of("Cobol")));
		String answer = get("/api/trainings/recommended", ahmed).andReturn().getResponse().getContentAsString();
		assertThat(JsonPath.<List<String>>read(answer, "$[*].training.id")).contains(second).doesNotContain(training);
		assertThat(JsonPath.<List<Integer>>read(answer, "$[?(@.training.id=='" + second + "')].offers")).containsExactly(2);

		// Already followed: no longer recommended
		String session = created(post("/api/trainings/" + second + "/sessions", mohamed, session(5)));
		expect(post("/api/sessions/" + session + "/enrollments", ahmed), 201);
		answer = get("/api/trainings/recommended", ahmed).andReturn().getResponse().getContentAsString();
		assertThat(JsonPath.<List<String>>read(answer, "$[*].training.id")).doesNotContain(second);
	}

	private static String online(LocalDate day, String link) {
		return """
				{"startDate":"%s","endDate":"%s","capacity":5,"mode":"ONLINE","meetingLink":"%s"}"""
				.formatted(day, day, link);
	}
}
