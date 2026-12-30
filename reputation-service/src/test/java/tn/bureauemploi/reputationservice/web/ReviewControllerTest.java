package tn.bureauemploi.reputationservice.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

	private ResultActions putJson(String url, JwtRequestPostProcessor user, String body) throws Exception {
		return mvc.perform(put(url).with(user).contentType(MediaType.APPLICATION_JSON).content(body));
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

		// the decision is final: the company cannot contest it again
		mvc.perform(get("/api/reviews/company/" + company)).andExpect(jsonPath("$[0].keptAfterDispute").value(true));
		postJson("/api/reviews/" + id + "/dispute", as(sarah, "RECRUTEUR"), "{\"reason\":\"Again\"}")
			.andExpect(status().isConflict());
	}

	@Test
	void rejectNeedsANoteAndTheAuthorCanCorrect() throws Exception {
		String id = newReview();
		postJson("/api/reviews/" + id + "/moderate", as(nadia, "AGENT_MEDIATION"), "{\"decision\":\"REJECT\"}")
			.andExpect(status().isBadRequest());
		postJson("/api/reviews/" + id + "/moderate", as(nadia, "AGENT_MEDIATION"),
				"{\"decision\":\"REJECT\",\"note\":\"No proof of work link\"}")
			.andExpect(jsonPath("$.status").value("REJECTED"));
		// the author sees why
		mvc.perform(get("/api/reviews/me").with(as(ahmed, "CANDIDAT")))
			.andExpect(jsonPath("$[0].moderationNote").value("No proof of work link"));
		// the agent cannot change the decision alone
		postJson("/api/reviews/" + id + "/moderate", as(nadia, "AGENT_MEDIATION"),
				"{\"decision\":\"APPROVE\",\"authorVerified\":true}")
			.andExpect(status().isConflict());
		// only the author corrects it, and it waits for an agent again
		String text = "{\"rating\":3,\"comment\":\"Long days in summer\"}";
		putJson("/api/reviews/" + id, as(UUID.randomUUID(), "CANDIDAT"), text).andExpect(status().isForbidden());
		putJson("/api/reviews/" + id, as(ahmed, "CANDIDAT"), text)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("PENDING"))
			.andExpect(jsonPath("$.comment").value("Long days in summer"))
			.andExpect(jsonPath("$.moderationNote").isEmpty());
		// once published, the text no longer changes
		postJson("/api/reviews/" + id + "/moderate", as(nadia, "AGENT_MEDIATION"),
				"{\"decision\":\"APPROVE\",\"authorVerified\":true,\"note\":\"Payslip checked\"}")
			.andExpect(status().isOk());
		putJson("/api/reviews/" + id, as(ahmed, "CANDIDAT"), text).andExpect(status().isConflict());
	}

	/** nadia must know who wrote it, the public and the company must not. */
	@Test
	void onlyTheAgentsAndTheAdminSeeTheNameOfTheAuthor() throws Exception {
		JwtRequestPostProcessor author = jwt().jwt(j -> j.subject(ahmed.toString()).claim("name", "Ahmed Ben Ali"))
				.authorities(new SimpleGrantedAuthority("ROLE_CANDIDAT"));
		String id = JsonPath.read(postJson("/api/reviews", author,
				"{\"recruiterId\":\"" + company + "\",\"rating\":2,\"comment\":\"Bad\"}")
			.andReturn().getResponse().getContentAsString(), "$.id");
		postJson("/api/reviews/" + id + "/moderate", as(nadia, "AGENT_MEDIATION"),
				"{\"decision\":\"APPROVE\",\"authorVerified\":true,\"note\":\"Payslip\"}")
			.andExpect(jsonPath("$.authorName").value("Ahmed Ben Ali"));
		mvc.perform(get("/api/reviews").with(as(UUID.randomUUID(), "ADMIN")))
			.andExpect(jsonPath("$[0].authorName").value("Ahmed Ben Ali"));
		String seenByAll = mvc.perform(get("/api/reviews/company/" + company)).andExpect(status().isOk())
			.andReturn().getResponse().getContentAsString();
		String seenByCompany = postJson("/api/reviews/" + id + "/response", as(sarah, "RECRUTEUR"),
				"{\"response\":\"Sorry\"}").andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		for (String text : java.util.List.of(seenByAll, seenByCompany)) {
			org.assertj.core.api.Assertions.assertThat(text).doesNotContain("Ahmed").doesNotContain(ahmed.toString());
		}
	}

	/** The follow-ups after hiring tell the agent if the author worked there. */
	@Test
	void theAgentSeesTheWorkLink() throws Exception {
		String id = newReview();
		mvc.perform(get("/api/reviews").with(as(nadia, "AGENT_MEDIATION")))
			.andExpect(jsonPath("$[0].authorKeycloakId").value(ahmed.toString()))
			.andExpect(jsonPath("$[0].workLink").value("NONE"));
		String publish = "{\"decision\":\"APPROVE\",\"authorVerified\":true}";
		// nothing on this website proves it: the agent writes how they checked
		postJson("/api/reviews/" + id + "/moderate", as(nadia, "AGENT_MEDIATION"), publish)
			.andExpect(status().isBadRequest());

		String followUp = JsonPath.read(postJson("/api/follow-ups", as(nadia, "AGENT_MEDIATION"),
				"{\"applicationId\":\"" + UUID.randomUUID() + "\",\"candidateId\":\"" + ahmed
						+ "\",\"recruiterId\":\"" + company + "\"}")
			.andReturn().getResponse().getContentAsString(), "$.id");
		mvc.perform(get("/api/reviews/" + id).with(as(nadia, "AGENT_MEDIATION")))
			.andExpect(jsonPath("$.workLink").value("HIRE_NOT_CONFIRMED"));
		postJson("/api/follow-ups/" + followUp + "/confirm-hire", as(nadia, "AGENT_MEDIATION"), "");
		mvc.perform(get("/api/reviews/" + id).with(as(nadia, "AGENT_MEDIATION")))
			.andExpect(jsonPath("$.workLink").value("HIRE_CONFIRMED"));
		postJson("/api/reviews/" + id + "/moderate", as(nadia, "AGENT_MEDIATION"), publish)
			.andExpect(status().isOk());
		// the author does not see this information
		mvc.perform(get("/api/reviews/me").with(as(ahmed, "CANDIDAT")))
			.andExpect(jsonPath("$[0].workLink").isEmpty());
	}

	@Test
	void aVisitorReadsTheReviewsAndTheAverage() throws Exception {
		String id = newReview();
		mvc.perform(get("/api/reviews/ratings")).andExpect(jsonPath("$.length()").value(0));   // still pending
		postJson("/api/reviews/" + id + "/moderate", as(nadia, "AGENT_MEDIATION"),
				"{\"decision\":\"APPROVE\",\"authorVerified\":true,\"note\":\"Contract checked\"}");
		mvc.perform(get("/api/reviews/company/" + company))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0].rating").value(2))
			.andExpect(jsonPath("$[0].authorKeycloakId").doesNotExist())
			.andExpect(jsonPath("$[0].moderationNote").doesNotExist());
		mvc.perform(get("/api/reviews/ratings"))
			.andExpect(jsonPath("$[0].recruiterId").value(company.toString()))
			.andExpect(jsonPath("$[0].average").value(2.0))
			.andExpect(jsonPath("$[0].reviews").value(1));
		mvc.perform(get("/api/reviews")).andExpect(status().isUnauthorized());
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
				"{\"decision\":\"APPROVE\",\"authorVerified\":true,\"note\":\"Contract checked\"}")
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
