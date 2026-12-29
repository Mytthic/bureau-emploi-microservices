package tn.bureauemploi.reputationservice.web;

import static org.mockito.ArgumentMatchers.any;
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

import tn.bureauemploi.reputationservice.client.CompanyDirectory;
import tn.bureauemploi.reputationservice.exception.NotFoundException;

/** Whole review life cycle: post -> moderate -> reply -> dispute -> keep / reject. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ReviewControllerTest {

	@Autowired MockMvc mvc;
	@MockitoBean CompanyDirectory companies;   // no real call to MS2: every company exists

	private final UUID ahmed = UUID.randomUUID();
	private final UUID nadia = UUID.randomUUID();
	private final UUID sarah = UUID.randomUUID();
	private final UUID company = sarah;   // the id of a company = the Keycloak id of its recruiter

	private JwtRequestPostProcessor as(UUID sub, String role) {
		return jwt().jwt(j -> j.subject(sub.toString())).authorities(new SimpleGrantedAuthority("ROLE_" + role));
	}

	private ResultActions postJson(String url, JwtRequestPostProcessor user, String body) throws Exception {
		return mvc.perform(post(url).with(user).contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private String newReview() throws Exception {
		String json = postJson("/api/reviews", as(ahmed, "CANDIDAT"),
				"{\"recruiterId\":\"" + company + "\",\"rating\":2,\"comment\":\"12 hours a day\"}")
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.status").value("PENDING"))
			.andReturn().getResponse().getContentAsString();
		return JsonPath.read(json, "$.id");
	}

	@BeforeEach
	void nadiaHasAnAgentProfile() throws Exception {
		postJson("/api/agents/me", as(nadia, "AGENT_MEDIATION"), "{\"firstName\":\"Nadia\",\"lastName\":\"B\"}")
			.andExpect(status().isCreated());
	}

	@Test
	void fullLifeCycle() throws Exception {
		String id = newReview();

		// pending reviews are not public
		mvc.perform(get("/api/reviews/company/" + company).with(as(sarah, "RECRUTEUR")))
			.andExpect(jsonPath("$.length()").value(0));

		// can't publish without verifying the author
		postJson("/api/reviews/" + id + "/moderate", as(nadia, "AGENT_MEDIATION"),
				"{\"decision\":\"APPROVE\",\"authorVerified\":false}")
			.andExpect(status().isConflict());

		postJson("/api/reviews/" + id + "/moderate", as(nadia, "AGENT_MEDIATION"),
				"{\"decision\":\"APPROVE\",\"authorVerified\":true,\"note\":\"Contract checked\"}")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("PUBLISHED"))
			.andExpect(jsonPath("$.agentId").exists());

		// public view hides the author
		mvc.perform(get("/api/reviews/company/" + company).with(as(sarah, "RECRUTEUR")))
			.andExpect(jsonPath("$.length()").value(1))
			.andExpect(jsonPath("$[0].authorKeycloakId").doesNotExist());

		postJson("/api/reviews/" + id + "/response", as(sarah, "RECRUTEUR"), "{\"response\":\"We changed the schedule\"}")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.recruiterResponse").value("We changed the schedule"));

		postJson("/api/reviews/" + id + "/dispute", as(sarah, "RECRUTEUR"), "{\"reason\":\"False\"}")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("DISPUTED"))
			.andExpect(jsonPath("$.authorKeycloakId").doesNotExist());

		// still visible while disputed
		mvc.perform(get("/api/reviews/company/" + company).with(as(ahmed, "CANDIDAT")))
			.andExpect(jsonPath("$[0].status").value("DISPUTED"));

		// Nadia keeps it
		postJson("/api/reviews/" + id + "/moderate", as(nadia, "AGENT_MEDIATION"),
				"{\"decision\":\"APPROVE\",\"authorVerified\":true}")
			.andExpect(jsonPath("$.status").value("PUBLISHED"));
	}

	@Test
	void rejectNeedsANoteAndIsFinal() throws Exception {
		String id = newReview();
		postJson("/api/reviews/" + id + "/moderate", as(nadia, "AGENT_MEDIATION"), "{\"decision\":\"REJECT\"}")
			.andExpect(status().isBadRequest());
		postJson("/api/reviews/" + id + "/moderate", as(nadia, "AGENT_MEDIATION"),
				"{\"decision\":\"REJECT\",\"note\":\"No proof of work link\"}")
			.andExpect(jsonPath("$.status").value("REJECTED"));
		// the author sees why
		mvc.perform(get("/api/reviews/me").with(as(ahmed, "CANDIDAT")))
			.andExpect(jsonPath("$[0].moderationNote").value("No proof of work link"));
		// rejected is final
		postJson("/api/reviews/" + id + "/moderate", as(nadia, "AGENT_MEDIATION"),
				"{\"decision\":\"APPROVE\",\"authorVerified\":true}")
			.andExpect(status().isConflict());
	}

	@Test
	void rules() throws Exception {
		String id = newReview();
		// same company twice
		postJson("/api/reviews", as(ahmed, "CANDIDAT"),
				"{\"recruiterId\":\"" + company + "\",\"rating\":5,\"comment\":\"again\"}")
			.andExpect(status().isConflict());
		// bad rating
		postJson("/api/reviews", as(ahmed, "CANDIDAT"),
				"{\"recruiterId\":\"" + UUID.randomUUID() + "\",\"rating\":7,\"comment\":\"x\"}")
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.fields.rating").exists());
		// recruiter can't post, candidate can't moderate or dispute
		postJson("/api/reviews", as(sarah, "RECRUTEUR"),
				"{\"recruiterId\":\"" + company + "\",\"rating\":5,\"comment\":\"x\"}")
			.andExpect(status().isForbidden());
		postJson("/api/reviews/" + id + "/moderate", as(ahmed, "CANDIDAT"), "{\"decision\":\"APPROVE\",\"authorVerified\":true}")
			.andExpect(status().isForbidden());
		// can't dispute a pending review
		postJson("/api/reviews/" + id + "/dispute", as(sarah, "RECRUTEUR"), "{\"reason\":\"x\"}")
			.andExpect(status().isConflict());
		// queue
		mvc.perform(get("/api/reviews?status=PENDING").with(as(nadia, "AGENT_MEDIATION")))
			.andExpect(jsonPath("$[0].id").value(id));
		mvc.perform(get("/api/reviews?status=WRONG").with(as(nadia, "AGENT_MEDIATION")))
			.andExpect(status().isBadRequest());
	}

	@Test
	void aRecruiterOnlyAnswersForTheirOwnCompany() throws Exception {
		String id = newReview();
		postJson("/api/reviews/" + id + "/moderate", as(nadia, "AGENT_MEDIATION"),
				"{\"decision\":\"APPROVE\",\"authorVerified\":true}")
			.andExpect(status().isOk());

		UUID otherRecruiter = UUID.randomUUID();
		postJson("/api/reviews/" + id + "/response", as(otherRecruiter, "RECRUTEUR"), "{\"response\":\"x\"}")
			.andExpect(status().isForbidden());
		postJson("/api/reviews/" + id + "/dispute", as(otherRecruiter, "RECRUTEUR"), "{\"reason\":\"x\"}")
			.andExpect(status().isForbidden());
	}

	@Test
	void anUnknownCompanyCannotBeReviewed() throws Exception {
		doThrow(new NotFoundException("unknown")).when(companies).requireCompany(any());
		postJson("/api/reviews", as(ahmed, "CANDIDAT"),
				"{\"recruiterId\":\"" + UUID.randomUUID() + "\",\"rating\":4,\"comment\":\"x\"}")
			.andExpect(status().isNotFound());
	}
}
