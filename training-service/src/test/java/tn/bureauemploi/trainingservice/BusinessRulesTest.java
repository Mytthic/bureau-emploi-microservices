package tn.bureauemploi.trainingservice;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

/** Business rules (MS4 document, section 10). */
class BusinessRulesTest extends ApiTest {

	@Test
	void aTrainingMustBeApprovedBeforePublication() throws Exception {
		expect(post("/api/trainers/me", mohamed, TRAINER), 201);
		expect(post("/api/trainers/me", mohamed, TRAINER), 409);   // only one profile
		String training = submitted(TRAINING);
		expect(post("/api/trainings/" + training + "/publish", mohamed), 409);
		expect(post("/api/trainings/" + training + "/sessions", mohamed, session(5)), 409);
		expect(post("/api/trainings/" + training + "/approve", admin), 200);

		// Editing an approved training: the admin must approve again
		call(HttpMethod.PUT, "/api/trainings/" + training, mohamed, TRAINING)
				.andExpect(jsonPath("$.status").value("SUBMITTED"));
		expect(post("/api/trainings/" + training + "/publish", mohamed), 409);
	}

	@Test
	void wrongValuesAreRefused() throws Exception {
		String training = publishedTraining();
		String url = "/api/trainings/" + training + "/sessions";
		expect(post(url, mohamed, session(0)), 400);
		String day = "{\"startDate\":\"%s\",\"endDate\":\"%s\",\"capacity\":5,\"mode\":\"%s\"}";
		LocalDate today = LocalDate.now();
		expect(post(url, mohamed, day.formatted(today.plusDays(5), today.plusDays(4), "ONLINE")), 400);
		expect(post(url, mohamed, day.formatted(today.minusDays(1), today, "ONLINE")), 400);
		expect(post(url, mohamed, day.formatted(today, today, "ONSITE")), 400);   // no location
		expect(post(url, mohamed, day.formatted(today, today, "MOON")), 400);
		expect(post(url, mohamed, day.formatted(today, today, "ONLINE")), 201);
		expect(post(url, mohamed, session(5, today.plusYears(1).plusDays(1), today.plusYears(1).plusDays(2))), 400);
		expect(post(url, mohamed, session(5, today.plusDays(9), today.plusYears(1).plusDays(10))), 400);
		post("/api/trainings", mohamed, "{\"title\":\"\"}").andExpect(jsonPath("$.fields.title").exists());
		expect(get("/api/trainings/not-a-uuid", null), 400);
	}

	@Test
	void oneSeatPerCandidateAndNoOverbooking() throws Exception {
		String url = "/api/sessions/" + openSession(1) + "/enrollments";
		User ali = User.of("Ali", "CANDIDAT");
		String enrollment = created(post(url, ahmed));
		expect(post(url, ahmed), 409);   // already enrolled
		expect(post(url, ali), 409);     // full

		// Ahmed cancels: the seat is free, Ali takes it. Ahmed can come back only if a seat is free
		expect(post("/api/enrollments/" + enrollment + "/cancel", ahmed), 200);
		String second = created(post(url, ali));
		expect(post(url, ahmed), 409);
		expect(post("/api/enrollments/" + second + "/cancel", ali), 200);
		post(url, ahmed).andExpect(jsonPath("$.id").value(enrollment));   // same row, no duplicate
	}

	@Test
	void aSessionCannotStartBeforeItsDate() throws Exception {
		String training = publishedTraining();
		String session = created(post("/api/trainings/" + training + "/sessions", mohamed,
				session(5, LocalDate.now().plusDays(1), LocalDate.now().plusDays(3))));
		expect(post("/api/sessions/" + session + "/start", mohamed), 409);
		get("/api/sessions/" + session, mohamed).andExpect(jsonPath("$.status").value("SCHEDULED"));
	}

	@Test
	void afterTheStartNobodyEntersAndNobodyCancels() throws Exception {
		String session = openSession(5);
		String enrollment = created(post("/api/sessions/" + session + "/enrollments", ahmed));
		String progress = "/api/enrollments/" + enrollment + "/progress";
		expect(patch(progress, mohamed, "{\"progressPercentage\":10}"), 409);   // not started
		expect(post("/api/sessions/" + session + "/start", mohamed), 200);
		expect(post("/api/sessions/" + session + "/start", mohamed), 409);
		expect(post("/api/sessions/" + session + "/enrollments", User.of("Ali", "CANDIDAT")), 409);
		expect(post("/api/enrollments/" + enrollment + "/cancel", ahmed), 409);
		expect(patch(progress, mohamed, "{\"progressPercentage\":101}"), 400);
		expect(patch(progress, mohamed, "{\"progressPercentage\":-1}"), 400);

		// FAILED: no certificate, and the decision is final
		String result = "/api/enrollments/" + enrollment + "/result";
		expect(patch(result, mohamed, "{\"finalResult\":\"FAILED\"}"), 200);
		expect(patch(result, mohamed, "{\"finalResult\":\"PASSED\"}"), 409);
		expect(post("/api/enrollments/" + enrollment + "/certificate", mohamed), 409);
	}

	@Test
	void cancelledSessionThenArchivedTraining() throws Exception {
		String training = publishedTraining();
		String session = created(post("/api/trainings/" + training + "/sessions", mohamed, session(5)));
		expect(post("/api/sessions/" + session + "/enrollments", ahmed), 201);
		expect(post("/api/trainings/" + training + "/archive", mohamed), 409);   // a session is planned
		expect(post("/api/sessions/" + session + "/cancel", mohamed), 200);
		get("/api/enrollments/me", ahmed).andExpect(jsonPath("$[0].status").value("CANCELLED"));
		expect(post("/api/trainings/" + training + "/archive", mohamed), 200);
		expect(get("/api/trainings/" + training, null), 404);   // out of the catalogue
	}

	@Test
	void theCatalogueCanBeFiltered() throws Exception {
		expect(post("/api/trainers/me", mohamed, TRAINER), 201);
		String training = submitted("""
				{"title":"Pastry basics","description":"Cakes","category":"Cooking","durationHours":12}""");
		expect(post("/api/trainings/" + training + "/approve", admin), 200);
		expect(post("/api/trainings/" + training + "/publish", mohamed), 200);
		get("/api/trainings?category=cooking&search=PASTRY", null).andExpect(jsonPath("$.length()").value(1));
		get("/api/trainings?category=cooking&search=spring", null).andExpect(jsonPath("$.length()").value(0));
	}
}
