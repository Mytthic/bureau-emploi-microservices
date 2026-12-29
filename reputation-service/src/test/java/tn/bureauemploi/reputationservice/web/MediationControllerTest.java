package tn.bureauemploi.reputationservice.web;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.reputationservice.client.CompanyDirectory;

/** Dashboard counts + the OpenAPI contract is served. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class MediationControllerTest {

	@Autowired MockMvc mvc;
	@MockitoBean CompanyDirectory companies;   // no real call to MS2: every company exists

	private JwtRequestPostProcessor as(UUID sub, String role) {
		return jwt().jwt(j -> j.subject(sub.toString())).authorities(new SimpleGrantedAuthority("ROLE_" + role));
	}

	@Test
	void dashboardCountsWaitingWork() throws Exception {
		UUID nadia = UUID.randomUUID();
		mvc.perform(post("/api/agents/me").with(as(nadia, "AGENT_MEDIATION"))
				.contentType(MediaType.APPLICATION_JSON).content("{\"firstName\":\"Nadia\",\"lastName\":\"B\"}"));
		mvc.perform(post("/api/complaint-requests").with(as(UUID.randomUUID(), "CANDIDAT"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"targetRecruiterId\":\"" + UUID.randomUUID() + "\",\"subject\":\"x\",\"description\":\"y\"}"));

		mvc.perform(get("/api/mediation/dashboard").with(as(nadia, "AGENT_MEDIATION")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.agent.firstName").value("Nadia"))
			.andExpect(jsonPath("$.newComplaintRequests").value(1))
			.andExpect(jsonPath("$.myOpenComplaints").value(0));

		mvc.perform(get("/api/mediation/dashboard").with(as(UUID.randomUUID(), "CANDIDAT")))
			.andExpect(status().isForbidden());
	}

	@Test
	void openApiContractIsPublic() throws Exception {
		mvc.perform(get("/v3/api-docs"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.info.title").value("MS5 - Reputation & Mediation Service"))
			.andExpect(jsonPath("$.paths['/api/complaint-requests/{id}/approve']").exists());
	}
}
