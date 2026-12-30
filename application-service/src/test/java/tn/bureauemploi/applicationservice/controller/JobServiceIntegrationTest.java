package tn.bureauemploi.applicationservice.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

import feign.FeignException;
import tn.bureauemploi.applicationservice.client.CandidateServiceApi;
import tn.bureauemploi.applicationservice.client.JobServiceApi;
import tn.bureauemploi.applicationservice.client.JobServiceApi.JobOfferSummary;

/** ms3.job-service.mode = remote: MS3 asks job-service (replaced here by a mock) about the offers. */
@SpringBootTest(properties = "ms3.job-service.mode=remote")
@AutoConfigureMockMvc
@Transactional
class JobServiceIntegrationTest {

	private static final UUID AHMED = UUID.randomUUID();
	private static final UUID SARAH = UUID.randomUUID();
	private static final UUID OTHER_RECRUITER = UUID.randomUUID();
	private static final UUID OFFER = UUID.randomUUID();

	@Autowired MockMvc mvc;
	@MockitoBean JobServiceApi jobService;
	@MockitoBean CandidateServiceApi candidateService;

	@BeforeEach
	void ahmedsCv() {
		given(candidateService.downloadMyCv(any())).willReturn(ResponseEntity.ok()
				.header("Content-Disposition", "attachment; filename=\"ahmed.pdf\"").body("%PDF-1.4".getBytes()));
	}

	private void sarahsOffer(boolean open) {
		given(jobService.summaries(List.of(OFFER)))
				.willReturn(List.of(new JobOfferSummary(OFFER, "Java developer", "TechSolutions", SARAH, open)));
	}

	private static RequestPostProcessor user(UUID id, String role) {
		return jwt().jwt(j -> j.subject(id.toString()).claim("preferred_username", "user"))
				.authorities(new SimpleGrantedAuthority("ROLE_" + role));
	}

	private ResultActions ahmedApplies() throws Exception {
		return mvc.perform(post("/api/applications").with(user(AHMED, "CANDIDAT"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"jobOfferId\":\"%s\",\"cvId\":\"%s\"}".formatted(OFFER, UUID.randomUUID())));
	}

	private ResultActions startReview(String applicationId, UUID recruiter) throws Exception {
		return mvc.perform(patch("/api/applications/" + applicationId + "/status").with(user(recruiter, "RECRUTEUR"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"status\":\"UNDER_REVIEW\"}"));
	}

	@Test
	void onlyTheOwnerOfTheOfferSeesAndProcessesTheApplication() throws Exception {
		sarahsOffer(true);
		String json = ahmedApplies().andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		String id = JsonPath.read(json, "$.id");

		mvc.perform(get("/api/applications/received").with(user(OTHER_RECRUITER, "RECRUTEUR")))
				.andExpect(jsonPath("$.length()").value(0));
		startReview(id, OTHER_RECRUITER).andExpect(status().isForbidden());

		mvc.perform(get("/api/applications/received").with(user(SARAH, "RECRUTEUR")))
				.andExpect(jsonPath("$[0].id").value(id));
		startReview(id, SARAH).andExpect(status().isOk());
	}

	@Test
	void aClosedOrUnknownOfferCannotReceiveApplications() throws Exception {
		sarahsOffer(false);
		ahmedApplies().andExpect(status().isConflict());
		given(jobService.summaries(anyList())).willReturn(List.of());
		ahmedApplies().andExpect(status().isConflict());
	}

	@Test
	void jobServiceDownGives503() throws Exception {
		given(jobService.summaries(anyList())).willThrow(mock(FeignException.class));
		ahmedApplies().andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.message").value("The job offers are not available, try again later."));
	}

	@Test
	void theCvOfTheDossierIsCopied() throws Exception {
		sarahsOffer(true);
		ahmedApplies().andExpect(status().isCreated()).andExpect(jsonPath("$.cvFileName").value("ahmed.pdf"));
	}

	@Test
	void aCvThatIsNotInTheDossier_orAWordFile_isRefused() throws Exception {
		sarahsOffer(true);
		given(candidateService.downloadMyCv(any())).willReturn(ResponseEntity.ok("a Word file".getBytes()));
		ahmedApplies().andExpect(status().isBadRequest());
		given(candidateService.downloadMyCv(any())).willThrow(mock(FeignException.NotFound.class));
		ahmedApplies().andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("This CV is not in your dossier."));
	}
}
