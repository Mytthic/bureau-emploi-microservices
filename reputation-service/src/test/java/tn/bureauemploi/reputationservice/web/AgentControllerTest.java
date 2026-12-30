package tn.bureauemploi.reputationservice.web;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Tests of /api/agents with fake logged-in users (no Keycloak needed):
 * jwt() builds a token with a "sub" and Spring roles.
 * @Transactional: everything written in a test is rolled back at the end.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AgentControllerTest {

	@Autowired MockMvc mvc;

	private static final String NADIA_BODY =
			"{\"firstName\":\"Nadia\",\"lastName\":\"Ben Salah\",\"specialty\":\"Working conditions\"}";

	private JwtRequestPostProcessor user(UUID sub, String role) {
		return jwt().jwt(j -> j.subject(sub.toString()))
				.authorities(new SimpleGrantedAuthority("ROLE_" + role));
	}

	@Test
	void agentCreatesAndReadsHerProfile() throws Exception {
		UUID nadia = UUID.randomUUID();
		mvc.perform(post("/api/agents/me").with(user(nadia, "AGENT_MEDIATION"))
				.contentType(MediaType.APPLICATION_JSON).content(NADIA_BODY))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.keycloakUserId").value(nadia.toString()))
			.andExpect(jsonPath("$.active").value(true));

		mvc.perform(get("/api/agents/me").with(user(nadia, "AGENT_MEDIATION")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.firstName").value("Nadia"));

		// second profile for the same account -> 409
		mvc.perform(post("/api/agents/me").with(user(nadia, "AGENT_MEDIATION"))
				.contentType(MediaType.APPLICATION_JSON).content(NADIA_BODY))
			.andExpect(status().isConflict());
	}

	@Test
	void agentChangesHerProfileButNotTheActiveFlag() throws Exception {
		UUID nadia = UUID.randomUUID();
		String body = "{\"firstName\":\" Nadia \",\"lastName\":\"Trabelsi\",\"specialty\":\"Salaries\",\"active\":false}";

		// no profile yet -> 404
		mvc.perform(put("/api/agents/me").with(user(nadia, "AGENT_MEDIATION"))
				.contentType(MediaType.APPLICATION_JSON).content(body))
			.andExpect(status().isNotFound());

		mvc.perform(post("/api/agents/me").with(user(nadia, "AGENT_MEDIATION"))
				.contentType(MediaType.APPLICATION_JSON).content(NADIA_BODY));
		mvc.perform(put("/api/agents/me").with(user(nadia, "AGENT_MEDIATION"))
				.contentType(MediaType.APPLICATION_JSON).content(body))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.firstName").value("Nadia"))
			.andExpect(jsonPath("$.lastName").value("Trabelsi"))
			.andExpect(jsonPath("$.specialty").value("Salaries"))
			.andExpect(jsonPath("$.active").value(true));

		mvc.perform(put("/api/agents/me").with(user(nadia, "CANDIDAT"))
				.contentType(MediaType.APPLICATION_JSON).content(body))
			.andExpect(status().isForbidden());
	}

	@Test
	void candidateCannotCreateAgentProfile() throws Exception {
		mvc.perform(post("/api/agents/me").with(user(UUID.randomUUID(), "CANDIDAT"))
				.contentType(MediaType.APPLICATION_JSON).content(NADIA_BODY))
			.andExpect(status().isForbidden());
	}

	@Test
	void missingFirstNameGives400WithFieldError() throws Exception {
		mvc.perform(post("/api/agents/me").with(user(UUID.randomUUID(), "AGENT_MEDIATION"))
				.contentType(MediaType.APPLICATION_JSON).content("{\"lastName\":\"X\"}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.fields.firstName").value("firstName is required"));
	}

	@Test
	void profileNotCreatedYetGives404() throws Exception {
		mvc.perform(get("/api/agents/me").with(user(UUID.randomUUID(), "AGENT_MEDIATION")))
			.andExpect(status().isNotFound());
	}

	@Test
	void onlyAdminCanDeactivate() throws Exception {
		UUID nadia = UUID.randomUUID();
		String json = mvc.perform(post("/api/agents/me").with(user(nadia, "AGENT_MEDIATION"))
				.contentType(MediaType.APPLICATION_JSON).content(NADIA_BODY))
			.andReturn().getResponse().getContentAsString();
		String id = com.jayway.jsonpath.JsonPath.read(json, "$.id");

		mvc.perform(patch("/api/agents/" + id + "/active").with(user(nadia, "AGENT_MEDIATION"))
				.contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
			.andExpect(status().isForbidden());

		mvc.perform(patch("/api/agents/" + id + "/active").with(user(UUID.randomUUID(), "ADMIN"))
				.contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.active").value(false));

		mvc.perform(get("/api/agents?active=false").with(user(UUID.randomUUID(), "ADMIN")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0].id").value(id));
	}

	@Test
	void unknownAgentGives404() throws Exception {
		mvc.perform(get("/api/agents/" + UUID.randomUUID()).with(user(UUID.randomUUID(), "ADMIN")))
			.andExpect(status().isNotFound());
	}

	@Test
	void noTokenGives401() throws Exception {
		mvc.perform(get("/api/agents")).andExpect(status().isUnauthorized());
	}
}
