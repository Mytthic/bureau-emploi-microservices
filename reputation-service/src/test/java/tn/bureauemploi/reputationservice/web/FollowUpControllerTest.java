package tn.bureauemploi.reputationservice.web;

import static org.assertj.core.api.Assertions.assertThat;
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
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

import tn.bureauemploi.reputationservice.client.CompanyDirectory;
import tn.bureauemploi.reputationservice.service.FollowUpService;

/** Follow-up: open -> confirm hire -> (complaint linked) -> close. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class FollowUpControllerTest {

	@Autowired MockMvc mvc;
	@MockitoBean CompanyDirectory companies;   // no real call to MS2: every company exists
	@Autowired FollowUpService followUpService;

	private final UUID ahmed = UUID.randomUUID();
	private final UUID nadia = UUID.randomUUID();

	private JwtRequestPostProcessor as(UUID sub, String role) {
		return jwt().jwt(j -> j.subject(sub.toString())).authorities(new SimpleGrantedAuthority("ROLE_" + role));
	}

	private ResultActions postJson(String url, JwtRequestPostProcessor user, String body) throws Exception {
		return mvc.perform(post(url).with(user).contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private String open(UUID candidate) throws Exception {
		String json = postJson("/api/follow-ups", as(nadia, "AGENT_MEDIATION"),
				"{\"applicationId\":\"" + UUID.randomUUID() + "\",\"candidateId\":\"" + candidate
						+ "\",\"recruiterId\":\"" + UUID.randomUUID() + "\"}")
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.status").value("PENDING_CONFIRMATION"))
			.andReturn().getResponse().getContentAsString();
		return JsonPath.read(json, "$.id");
	}

	private String complaintRequestBody(String followUpId) {
		return "{\"targetRecruiterId\":\"" + UUID.randomUUID()
				+ "\",\"subject\":\"Hours\",\"description\":\"12h\",\"followUpId\":\"" + followUpId + "\"}";
	}

	@BeforeEach
	void agent() throws Exception {
		postJson("/api/agents/me", as(nadia, "AGENT_MEDIATION"), "{\"firstName\":\"Nadia\",\"lastName\":\"B\"}");
	}

	@Test
	void lifeCycle() throws Exception {
		String id = open(ahmed);

		mvc.perform(get("/api/follow-ups/me").with(as(ahmed, "CANDIDAT")))
			.andExpect(jsonPath("$[0].id").value(id))
			.andExpect(jsonPath("$[0].agentName").value("Nadia B"))
			.andExpect(jsonPath("$[0].reviewed").value(false))
			.andExpect(jsonPath("$[0].notes").doesNotExist());   // the notes are for the agents

		// not confirmed yet: can't link a complaint, can't close
		postJson("/api/complaint-requests", as(ahmed, "CANDIDAT"), complaintRequestBody(id))
			.andExpect(status().isConflict());
		postJson("/api/follow-ups/" + id + "/close", as(nadia, "AGENT_MEDIATION"), "")
			.andExpect(status().isConflict());

		postJson("/api/follow-ups/" + id + "/confirm-hire", as(nadia, "AGENT_MEDIATION"), "{\"notes\":\"Started Monday\"}")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("ACTIVE"))
			.andExpect(jsonPath("$.hireConfirmedAt").exists());

		postJson("/api/complaint-requests", as(ahmed, "CANDIDAT"), complaintRequestBody(id))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.followUpId").value(id));

		postJson("/api/follow-ups/" + id + "/close", as(nadia, "AGENT_MEDIATION"), "{\"notes\":\"All good\"}")
			.andExpect(jsonPath("$.status").value("CLOSED"));
	}

	@Test
	void thePersonNeverStarted() throws Exception {
		String url = "/api/follow-ups/" + open(ahmed);
		postJson(url + "/not-started", as(ahmed, "CANDIDAT"), "").andExpect(status().isForbidden());
		postJson(url + "/not-started", as(nadia, "AGENT_MEDIATION"), "{\"notes\":\"Took another job\"}")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("CLOSED"))
			.andExpect(jsonPath("$.hireConfirmedAt").isEmpty());
		postJson(url + "/confirm-hire", as(nadia, "AGENT_MEDIATION"), "").andExpect(status().isConflict());

		String started = "/api/follow-ups/" + open(ahmed);
		postJson(started + "/confirm-hire", as(nadia, "AGENT_MEDIATION"), "");
		postJson(started + "/not-started", as(nadia, "AGENT_MEDIATION"), "").andExpect(status().isConflict());
	}

	@Test
	void rules() throws Exception {
		String app = UUID.randomUUID().toString();
		String body = "{\"applicationId\":\"" + app + "\",\"candidateId\":\"" + ahmed + "\",\"recruiterId\":\"" + UUID.randomUUID() + "\"}";
		postJson("/api/follow-ups", as(nadia, "AGENT_MEDIATION"), body).andExpect(status().isCreated());
		postJson("/api/follow-ups", as(nadia, "AGENT_MEDIATION"), body).andExpect(status().isConflict());
		postJson("/api/follow-ups", as(ahmed, "CANDIDAT"), body).andExpect(status().isForbidden());

		// a follow-up of someone else can't be linked
		String other = open(UUID.randomUUID());
		postJson("/api/follow-ups/" + other + "/confirm-hire", as(nadia, "AGENT_MEDIATION"), "");
		postJson("/api/complaint-requests", as(ahmed, "CANDIDAT"), complaintRequestBody(other))
			.andExpect(status().isForbidden());
	}

	@Test
	void eventIsIdempotent() {
		UUID app = UUID.randomUUID();
		assertThat(followUpService.openFromAcceptedApplication(app, ahmed, UUID.randomUUID())).isPresent();
		assertThat(followUpService.openFromAcceptedApplication(app, ahmed, UUID.randomUUID())).isEmpty();
	}
}
