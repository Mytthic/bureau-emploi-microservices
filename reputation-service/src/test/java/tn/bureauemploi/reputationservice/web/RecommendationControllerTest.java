package tn.bureauemploi.reputationservice.web;

import static org.mockito.Mockito.doThrow;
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

import tn.bureauemploi.reputationservice.client.CandidateDirectory;
import tn.bureauemploi.reputationservice.exception.NotFoundException;

/** Recommendation life cycle: write -> moderate -> read -> dispute. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RecommendationControllerTest {

	@Autowired MockMvc mvc;
	@MockitoBean CandidateDirectory candidates;   // no real call to MS1: every candidate exists

	private final UUID ahmed = UUID.randomUUID();   // candidateId = Keycloak id
	private final UUID nadia = UUID.randomUUID();
	private final UUID sarah = UUID.randomUUID();

	private JwtRequestPostProcessor as(UUID sub, String role) {
		return jwt().jwt(j -> j.subject(sub.toString())).authorities(new SimpleGrantedAuthority("ROLE_" + role));
	}

	private ResultActions postJson(String url, JwtRequestPostProcessor user, String body) throws Exception {
		return mvc.perform(post(url).with(user).contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private String recommend(UUID candidate) throws Exception {
		String json = postJson("/api/recommendations", as(sarah, "RECRUTEUR"),
				"{\"candidateId\":\"" + candidate + "\",\"professionalRelationship\":\"Manager\",\"content\":\"Reliable\"}")
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.status").value("PENDING"))
			.andReturn().getResponse().getContentAsString();
		return JsonPath.read(json, "$.id");
	}

	@BeforeEach
	void nadiaHasAnAgentProfile() throws Exception {
		postJson("/api/agents/me", as(nadia, "AGENT_MEDIATION"), "{\"firstName\":\"Nadia\",\"lastName\":\"B\"}");
	}

	@Test
	void lifeCycle() throws Exception {
		String id = recommend(ahmed);

		// recruiters don't see pending ones, the candidate does
		mvc.perform(get("/api/recommendations/candidate/" + ahmed).with(as(sarah, "RECRUTEUR")))
			.andExpect(jsonPath("$.length()").value(0));
		mvc.perform(get("/api/recommendations/me").with(as(ahmed, "CANDIDAT")))
			.andExpect(jsonPath("$[0].status").value("PENDING"));

		postJson("/api/recommendations/" + id + "/moderate", as(nadia, "AGENT_MEDIATION"), "{\"decision\":\"APPROVE\"}")
			.andExpect(jsonPath("$.status").value("APPROVED"));

		mvc.perform(get("/api/recommendations/candidate/" + ahmed).with(as(sarah, "RECRUTEUR")))
			.andExpect(jsonPath("$.length()").value(1))
			.andExpect(jsonPath("$[0].authorKeycloakId").doesNotExist());

		postJson("/api/recommendations/" + id + "/dispute", as(ahmed, "CANDIDAT"), "{\"reason\":\"Not true\"}")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("DISPUTED"));

		// hidden while disputed
		mvc.perform(get("/api/recommendations/candidate/" + ahmed).with(as(sarah, "RECRUTEUR")))
			.andExpect(jsonPath("$.length()").value(0));

		postJson("/api/recommendations/" + id + "/moderate", as(nadia, "AGENT_MEDIATION"),
				"{\"decision\":\"REJECT\",\"note\":\"Inaccurate\"}")
			.andExpect(jsonPath("$.status").value("REJECTED"));
	}

	@Test
	void rules() throws Exception {
		// can't recommend yourself
		postJson("/api/recommendations", as(ahmed, "CANDIDAT"),
				"{\"candidateId\":\"" + ahmed + "\",\"professionalRelationship\":\"Me\",\"content\":\"I am great\"}")
			.andExpect(status().isConflict());
		// can't recommend somebody who is not a candidate of MS1
		UUID unknown = UUID.randomUUID();
		doThrow(new NotFoundException("This candidate does not exist")).when(candidates).requireCandidate(unknown);
		postJson("/api/recommendations", as(sarah, "RECRUTEUR"),
				"{\"candidateId\":\"" + unknown + "\",\"professionalRelationship\":\"Manager\",\"content\":\"Reliable\"}")
			.andExpect(status().isNotFound());
		// only the candidate concerned can dispute
		String other = recommend(UUID.randomUUID());
		postJson("/api/recommendations/" + other + "/moderate", as(nadia, "AGENT_MEDIATION"), "{\"decision\":\"APPROVE\"}");
		postJson("/api/recommendations/" + other + "/dispute", as(ahmed, "CANDIDAT"), "{\"reason\":\"x\"}")
			.andExpect(status().isForbidden());
		// can't dispute a pending one
		String mine = recommend(ahmed);
		postJson("/api/recommendations/" + mine + "/dispute", as(ahmed, "CANDIDAT"), "{\"reason\":\"x\"}")
			.andExpect(status().isConflict());
		// reject needs a note
		postJson("/api/recommendations/" + mine + "/moderate", as(nadia, "AGENT_MEDIATION"), "{\"decision\":\"REJECT\"}")
			.andExpect(status().isBadRequest());
		// a trainer can't read references
		mvc.perform(get("/api/recommendations/candidate/" + ahmed).with(as(UUID.randomUUID(), "FORMATEUR")))
			.andExpect(status().isForbidden());
		// author follows what he wrote
		mvc.perform(get("/api/recommendations/written").with(as(sarah, "RECRUTEUR")))
			.andExpect(jsonPath("$.length()").value(2));
	}
}
