package tn.bureauemploi.reputationservice.web;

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

/** Request -> review -> approve (Complaint) -> actions -> resolve / escalate; or reject. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ComplaintFlowTest {

	@Autowired MockMvc mvc;
	@MockitoBean CompanyDirectory companies;   // no real call to MS2: every company exists

	private final UUID ahmed = UUID.randomUUID();
	private final UUID nadia = UUID.randomUUID();
	private final UUID otherAgent = UUID.randomUUID();
	private final UUID admin = UUID.randomUUID();

	private JwtRequestPostProcessor as(UUID sub, String role) {
		return jwt().jwt(j -> j.subject(sub.toString())).authorities(new SimpleGrantedAuthority("ROLE_" + role));
	}

	private ResultActions postJson(String url, JwtRequestPostProcessor user, String body) throws Exception {
		return mvc.perform(post(url).with(user).contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private String id(ResultActions r) throws Exception {
		return JsonPath.read(r.andReturn().getResponse().getContentAsString(), "$.id");
	}

	private String newRequest() throws Exception {
		return id(postJson("/api/complaint-requests", as(ahmed, "CANDIDAT"),
				"{\"targetRecruiterId\":\"" + UUID.randomUUID() + "\",\"subject\":\"Hours\",\"description\":\"12h a day\"}")
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.status").value("SUBMITTED")));
	}

	@BeforeEach
	void agents() throws Exception {
		postJson("/api/agents/me", as(nadia, "AGENT_MEDIATION"), "{\"firstName\":\"Nadia\",\"lastName\":\"B\"}");
		postJson("/api/agents/me", as(otherAgent, "AGENT_MEDIATION"), "{\"firstName\":\"Other\",\"lastName\":\"A\"}");
	}

	@Test
	void requestToResolvedComplaint() throws Exception {
		String req = newRequest();

		// must be taken (review) before a decision
		postJson("/api/complaint-requests/" + req + "/approve", as(nadia, "AGENT_MEDIATION"), "{\"type\":\"WORKING_HOURS\"}")
			.andExpect(status().isConflict());
		postJson("/api/complaint-requests/" + req + "/review", as(nadia, "AGENT_MEDIATION"), "")
			.andExpect(jsonPath("$.status").value("UNDER_REVIEW"));
		// another agent can't decide on Nadia's request
		postJson("/api/complaint-requests/" + req + "/approve", as(otherAgent, "AGENT_MEDIATION"), "{\"type\":\"WORKING_HOURS\"}")
			.andExpect(status().isForbidden());

		String complaint = id(postJson("/api/complaint-requests/" + req + "/approve", as(nadia, "AGENT_MEDIATION"),
				"{\"type\":\"WORKING_HOURS\"}")
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.status").value("OPEN")));

		// only one complaint per request
		postJson("/api/complaint-requests/" + req + "/approve", as(nadia, "AGENT_MEDIATION"), "{\"type\":\"SALARY\"}")
			.andExpect(status().isConflict());

		// Ahmed sees that a complaint was opened
		mvc.perform(get("/api/complaint-requests/me").with(as(ahmed, "CANDIDAT")))
			.andExpect(jsonPath("$[0].status").value("APPROVED"))
			.andExpect(jsonPath("$[0].complaintStatus").value("OPEN"));

		// can't resolve without mediating
		postJson("/api/complaints/" + complaint + "/resolve", as(nadia, "AGENT_MEDIATION"), "{\"resolution\":\"x\"}")
			.andExpect(status().isConflict());
		// confidential
		mvc.perform(get("/api/complaints/" + complaint).with(as(otherAgent, "AGENT_MEDIATION")))
			.andExpect(status().isForbidden());
		mvc.perform(get("/api/complaints/" + complaint).with(as(ahmed, "CANDIDAT")))
			.andExpect(status().isForbidden());

		postJson("/api/complaints/" + complaint + "/actions", as(nadia, "AGENT_MEDIATION"),
				"{\"actionType\":\"CONTACT_RECRUITER\",\"description\":\"Called the company\"}")
			.andExpect(status().isCreated());
		mvc.perform(get("/api/complaints/" + complaint).with(as(nadia, "AGENT_MEDIATION")))
			.andExpect(jsonPath("$.status").value("IN_MEDIATION"));

		postJson("/api/complaints/" + complaint + "/resolve", as(nadia, "AGENT_MEDIATION"),
				"{\"resolution\":\"Schedule back to 8h\"}")
			.andExpect(jsonPath("$.status").value("RESOLVED"))
			.andExpect(jsonPath("$.closedAt").exists());

		// closed: no more actions
		postJson("/api/complaints/" + complaint + "/actions", as(nadia, "AGENT_MEDIATION"),
				"{\"actionType\":\"OTHER\",\"description\":\"late\"}")
			.andExpect(status().isConflict());

		// admin audit: reads everything; other agent's list doesn't contain it
		mvc.perform(get("/api/complaints/" + complaint + "/actions").with(as(admin, "ADMIN")))
			.andExpect(jsonPath("$.length()").value(1));
		mvc.perform(get("/api/complaints").with(as(otherAgent, "AGENT_MEDIATION")))
			.andExpect(jsonPath("$.length()").value(0));
	}

	@Test
	void escalation() throws Exception {
		String req = newRequest();
		postJson("/api/complaint-requests/" + req + "/review", as(nadia, "AGENT_MEDIATION"), "");
		String complaint = id(postJson("/api/complaint-requests/" + req + "/approve", as(nadia, "AGENT_MEDIATION"),
				"{\"type\":\"HARASSMENT\"}"));
		postJson("/api/complaints/" + complaint + "/actions", as(nadia, "AGENT_MEDIATION"),
				"{\"actionType\":\"JOINT_MEETING\",\"description\":\"Meeting\",\"outcome\":\"No agreement\"}");
		postJson("/api/complaints/" + complaint + "/escalate", as(nadia, "AGENT_MEDIATION"),
				"{\"escalatedTo\":\"Labour inspectorate\",\"reason\":\"No agreement\"}")
			.andExpect(jsonPath("$.status").value("ESCALATED"))
			.andExpect(jsonPath("$.escalatedTo").value("Labour inspectorate"));
	}

	@Test
	void rejection() throws Exception {
		String req = newRequest();
		postJson("/api/complaint-requests/" + req + "/review", as(nadia, "AGENT_MEDIATION"), "");
		postJson("/api/complaint-requests/" + req + "/reject", as(nadia, "AGENT_MEDIATION"), "{}")
			.andExpect(status().isBadRequest());
		postJson("/api/complaint-requests/" + req + "/reject", as(nadia, "AGENT_MEDIATION"),
				"{\"reason\":\"No evidence; send your timesheets in a new request\"}")
			.andExpect(jsonPath("$.status").value("REJECTED"));
		mvc.perform(get("/api/complaint-requests/me").with(as(ahmed, "CANDIDAT")))
			.andExpect(jsonPath("$[0].rejectionReason").value("No evidence; send your timesheets in a new request"))
			.andExpect(jsonPath("$[0].complaintId").doesNotExist());
	}

	@Test
	void rolesAndValidation() throws Exception {
		postJson("/api/complaint-requests", as(UUID.randomUUID(), "RECRUTEUR"),
				"{\"targetRecruiterId\":\"" + UUID.randomUUID() + "\",\"subject\":\"x\",\"description\":\"y\"}")
			.andExpect(status().isForbidden());
		postJson("/api/complaint-requests", as(ahmed, "CANDIDAT"), "{\"subject\":\"x\"}")
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.fields.targetRecruiterId").exists())
			.andExpect(jsonPath("$.fields.description").exists());
		String req = newRequest();
		postJson("/api/complaint-requests/" + req + "/review", as(ahmed, "CANDIDAT"), "")
			.andExpect(status().isForbidden());
		postJson("/api/complaint-requests", as(ahmed, "CANDIDAT"),
				"{\"targetRecruiterId\":\"" + UUID.randomUUID() + "\",\"subject\":\"x\",\"description\":\"y\",\"followUpId\":\""
						+ UUID.randomUUID() + "\"}")
			.andExpect(status().isNotFound());
	}

	@Test
	void theSameRequestIsNotSentTwice() throws Exception {
		String body = "{\"targetRecruiterId\":\"" + UUID.randomUUID() + "\",\"subject\":\"%s\",\"description\":\"x\"}";
		String id = id(postJson("/api/complaint-requests", as(ahmed, "CANDIDAT"), body.formatted("Salary")));
		postJson("/api/complaint-requests", as(ahmed, "CANDIDAT"), body.formatted(" salary ")).andExpect(status().isConflict());
		postJson("/api/complaint-requests", as(ahmed, "CANDIDAT"), body.formatted("Holidays")).andExpect(status().isCreated());
		// refused: a new, better request is possible
		agent(nadia, "Nadia");
		postJson("/api/complaint-requests/" + id + "/review", as(nadia, "AGENT_MEDIATION"), "");
		postJson("/api/complaint-requests/" + id + "/reject", as(nadia, "AGENT_MEDIATION"), "{\"reason\":\"No dates\"}");
		postJson("/api/complaint-requests", as(ahmed, "CANDIDAT"), body.formatted("Salary")).andExpect(status().isCreated());
	}

	/** Nadia leaves: the admin gives her open cases to another agent, who finishes them. The candidate reads the end. */
	@Test
	void theAdminTransfersTheOpenCases() throws Exception {
		String from = agent(nadia, "Nadia");
		String to = agent(otherAgent, "Other");
		String request = newRequest();
		postJson("/api/complaint-requests/" + request + "/review", as(nadia, "AGENT_MEDIATION"), "");
		String complaint = id(postJson("/api/complaint-requests/" + request + "/approve", as(nadia, "AGENT_MEDIATION"),
				"{\"type\":\"SALARY\"}"));
		String waiting = newRequest();
		postJson("/api/complaint-requests/" + waiting + "/review", as(nadia, "AGENT_MEDIATION"), "");

		String transfer = "/api/agents/" + from + "/transfer";
		String body = "{\"agentId\":\"" + to + "\"}";
		postJson(transfer, as(nadia, "AGENT_MEDIATION"), body).andExpect(status().isForbidden());
		postJson(transfer, as(admin, "ADMIN"), "{\"agentId\":\"" + from + "\"}").andExpect(status().isConflict());
		mvc.perform(get("/api/agents/" + from).with(as(admin, "ADMIN"))).andExpect(jsonPath("$.openCases").value(2));
		postJson(transfer, as(admin, "ADMIN"), body)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.openCases").value(0));
		mvc.perform(get("/api/agents/" + to).with(as(admin, "ADMIN"))).andExpect(jsonPath("$.openCases").value(2));

		String url = "/api/complaints/" + complaint;
		mvc.perform(get(url).with(as(nadia, "AGENT_MEDIATION"))).andExpect(status().isForbidden());
		mvc.perform(get(url).with(as(otherAgent, "AGENT_MEDIATION")))
			.andExpect(jsonPath("$.agentName").value("Other A"))
			.andExpect(jsonPath("$.status").value("OPEN"));
		mvc.perform(get(url + "/actions").with(as(otherAgent, "AGENT_MEDIATION")))
			.andExpect(jsonPath("$[0].description").value("Case transferred from Nadia B to Other A"))
			.andExpect(jsonPath("$[0].agentName").isEmpty());
		postJson(url + "/actions", as(otherAgent, "AGENT_MEDIATION"), "{\"actionType\":\"OTHER\",\"description\":\"x\"}")
			.andExpect(jsonPath("$.agentName").value("Other A"));
		postJson(url + "/resolve", as(otherAgent, "AGENT_MEDIATION"), "{\"resolution\":\"Salary paid\"}");

		mvc.perform(get("/api/complaint-requests/me").with(as(ahmed, "CANDIDAT")))
			.andExpect(jsonPath("$[?(@.id=='" + request + "')].resolution").value("Salary paid"))
			.andExpect(jsonPath("$[?(@.id=='" + request + "')].agentName").value("Other A"));
		// confidential: the list that all the agents read does not say how it ended
		mvc.perform(get("/api/complaint-requests/" + request).with(as(nadia, "AGENT_MEDIATION")))
			.andExpect(jsonPath("$.resolution").isEmpty());
	}

	private String agent(UUID user, String firstName) throws Exception {
		mvc.perform(post("/api/agents/me").with(as(user, "AGENT_MEDIATION")).contentType(MediaType.APPLICATION_JSON)
				.content("{\"firstName\":\"" + firstName + "\",\"lastName\":\"B\"}"));
		return id(mvc.perform(get("/api/agents/me").with(as(user, "AGENT_MEDIATION"))));
	}
}
