package tn.bureauemploi.trainingservice;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import org.junit.jupiter.api.Test;

/** Who can do what (MS4 document, section 2). */
class AccessRulesTest extends ApiTest {

	@Test
	void withoutTokenOnlyTheCatalogueIsOpen() throws Exception {
		expect(get("/api/trainings", null), 200);
		expect(get("/api/trainings/mine", null), 401);
		expect(get("/api/trainings/all", null), 401);
		expect(get("/api/trainings/recommended", null), 401);
		expect(get("/api/trainings/recommended", mohamed), 403);
		expect(get("/api/trainings/categories", null), 200);
		expect(get("/api/certificates/verify/AAAA", null), 404);   // public, but this code does not exist
		expect(get("/api/enrollments/me", null), 401);
		expect(post("/api/trainings", null, TRAINING), 401);
	}

	@Test
	void eachRoleHasItsOwnActions() throws Exception {
		String training = publishedTraining();
		expect(post("/api/trainings", ahmed, TRAINING), 403);
		expect(post("/api/trainings", admin, TRAINING), 403);
		expect(post("/api/trainings/" + training + "/approve", mohamed), 403);   // never by the trainer himself
		expect(get("/api/trainings/all", mohamed), 403);
		String session = created(post("/api/trainings/" + training + "/sessions", mohamed, session(5)));
		expect(post("/api/sessions/" + session + "/enrollments", mohamed), 403);
		expect(post("/api/sessions/" + session + "/enrollments", User.of("Nadia", "AGENT_MEDIATION")), 403);
		expect(get("/api/sessions/" + session + "/enrollments", ahmed), 403);
	}

	@Test
	void aTrainerCannotTouchTheWorkOfAnotherTrainer() throws Exception {
		String training = publishedTraining();
		String session = created(post("/api/trainings/" + training + "/sessions", mohamed, session(5)));
		String enrollment = created(post("/api/sessions/" + session + "/enrollments", ahmed));

		User other = User.of("Other", "FORMATEUR");
		expect(post("/api/trainings", other, TRAINING), 409);   // no trainer profile yet
		expect(post("/api/trainers/me", other, TRAINER), 201);
		expect(post("/api/trainings/" + training + "/archive", other), 403);
		expect(post("/api/trainings/" + training + "/sessions", other, session(5)), 403);
		expect(post("/api/sessions/" + session + "/start", other), 403);
		expect(get("/api/sessions/" + session + "/enrollments", other), 403);
		expect(post("/api/sessions/" + session + "/start", mohamed), 200);
		expect(patch("/api/enrollments/" + enrollment + "/progress", other, "{\"progressPercentage\":10}"), 403);
	}

	@Test
	void aCertificateIsPrivate() throws Exception {
		String session = openSession(5);
		String enrollment = created(post("/api/sessions/" + session + "/enrollments", ahmed));
		expect(post("/api/enrollments/" + enrollment + "/cancel", User.of("Ali", "CANDIDAT")), 404);
		expect(post("/api/sessions/" + session + "/start", mohamed), 200);
		progress(enrollment, 100);
		expect(patch("/api/enrollments/" + enrollment + "/result", mohamed, "{\"finalResult\":\"PASSED\"}"), 200);
		String certificate = created(post("/api/enrollments/" + enrollment + "/certificate", mohamed));

		expect(get("/api/certificates/" + certificate + "/download", User.of("Ali", "CANDIDAT")), 403);
		expect(get("/api/certificates/" + certificate + "/download", mohamed), 200);
		expect(get("/api/certificates/" + certificate + "/download", admin), 200);
	}

	@Test
	void aDeactivatedTrainerCannotManageAnything() throws Exception {
		String profile = created(post("/api/trainers/me", mohamed, TRAINER));
		expect(patch("/api/trainers/" + profile + "/active", mohamed, "{\"active\":true}"), 403);
		patch("/api/trainers/" + profile + "/active", admin, "{\"active\":false}")
				.andExpect(jsonPath("$.active").value(false));
		expect(post("/api/trainings", mohamed, TRAINING), 409);
	}
}
