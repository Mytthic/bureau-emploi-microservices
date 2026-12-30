package tn.bureauemploi.trainingservice;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.jayway.jsonpath.JsonPath;

/**
 * Base of the API tests: sends real HTTP requests to the controllers, with a fake Keycloak.
 * The fake only replaces the signature check: the roles are read by our real KeycloakRoleConverter.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(ApiTest.FakeKeycloak.class)
public abstract class ApiTest {

	/** A user of the tests. Token = "id.name.ROLE". */
	public record User(UUID id, String name, String role) {

		public static User of(String name, String role) {
			return new User(UUID.randomUUID(), name, role);
		}

		String token() {
			return id + "." + name + "." + role;
		}
	}

	@TestConfiguration
	static class FakeKeycloak {

		@Bean
		JwtDecoder jwtDecoder() {
			return token -> {
				String[] parts = token.split("\\.");
				if (parts.length != 3) {
					throw new BadJwtException("bad token");
				}
				return Jwt.withTokenValue(token).header("alg", "none").subject(parts[0])
						.claim("preferred_username", parts[1]).claim("name", parts[1])
						.claim("realm_access", Map.of("roles", List.of(parts[2])))
						.issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(300)).build();
			};
		}
	}

	@Autowired
	protected MockMvc mvc;

	protected final User mohamed = User.of("Mohamed", "FORMATEUR");
	protected final User ahmed = User.of("Ahmed", "CANDIDAT");
	protected final User admin = User.of("Admin", "ADMIN");

	/** user = null: request without token. body = null: request without body. */
	protected ResultActions call(HttpMethod method, String url, User user, String body) throws Exception {
		MockHttpServletRequestBuilder builder = request(method, url);
		if (user != null) {
			builder.header("Authorization", "Bearer " + user.token());
		}
		if (body != null) {
			builder.contentType(MediaType.APPLICATION_JSON).content(body);
		}
		return mvc.perform(builder);
	}

	protected ResultActions get(String url, User user) throws Exception {
		return call(HttpMethod.GET, url, user, null);
	}

	protected ResultActions post(String url, User user) throws Exception {
		return call(HttpMethod.POST, url, user, null);
	}

	protected ResultActions post(String url, User user, String body) throws Exception {
		return call(HttpMethod.POST, url, user, body);
	}

	protected ResultActions patch(String url, User user, String body) throws Exception {
		return call(HttpMethod.PATCH, url, user, body);
	}

	protected static String id(ResultActions result) throws Exception {
		return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
	}

	// ------------------------------------------------ shortcuts used by several tests

	protected static final String TRAINER = """
			{"firstName":"Mohamed","lastName":"Ben Ali","specialty":"Java","qualification":"Engineer"}""";

	protected static final String TRAINING = """
			{"title":"Spring Boot","description":"Build a REST API","category":"IT","durationHours":30}""";

	/** A session of one day, today: the tests can start it and record the results. */
	protected static String session(int capacity) {
		return session(capacity, LocalDate.now(), LocalDate.now());
	}

	protected static String session(int capacity, LocalDate startDate, LocalDate endDate) {
		return """
				{"startDate":"%s","endDate":"%s","capacity":%d,"location":"Tunis","mode":"ONSITE"}"""
				.formatted(startDate, endDate, capacity);
	}

	protected static void expect(ResultActions result, int status) throws Exception {
		result.andExpect(r -> {
			int actual = r.getResponse().getStatus();
			if (actual != status) {
				throw new AssertionError("Expected " + status + " but got " + actual + ": "
						+ r.getResponse().getContentAsString());
			}
		});
	}

	protected static String created(ResultActions result) throws Exception {
		expect(result, 201);
		return id(result);
	}

	/** A training written by Mohamed and sent to the admin. Returns its id. */
	protected String submitted(String body) throws Exception {
		String training = created(post("/api/trainings", mohamed, body));
		expect(post("/api/trainings/" + training + "/submit", mohamed), 200);
		return training;
	}

	protected void progress(String enrollment, int percentage) throws Exception {
		expect(patch("/api/enrollments/" + enrollment + "/progress", mohamed,
				"{\"progressPercentage\":" + percentage + "}"), 200);
	}

	/** Trainer profile + training approved by the admin and published. Returns the training id. */
	protected String publishedTraining() throws Exception {
		expect(post("/api/trainers/me", mohamed, TRAINER), 201);
		String training = submitted(TRAINING);
		expect(post("/api/trainings/" + training + "/approve", admin), 200);
		expect(post("/api/trainings/" + training + "/publish", mohamed), 200);
		return training;
	}

	/** Returns the id of an open session with this number of seats. */
	protected String openSession(int capacity) throws Exception {
		return created(post("/api/trainings/" + publishedTraining() + "/sessions", mohamed, session(capacity)));
	}
}
