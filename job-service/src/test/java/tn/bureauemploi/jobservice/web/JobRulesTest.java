package tn.bureauemploi.jobservice.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

import feign.FeignException;
import tn.bureauemploi.jobservice.client.CandidateClient;
import tn.bureauemploi.jobservice.client.CandidateClient.CandidateSkill;
import tn.bureauemploi.jobservice.client.CandidateClient.Skill;
import tn.bureauemploi.jobservice.entity.JobOfferStatus;
import tn.bureauemploi.jobservice.messaging.JobOfferSubmittedEvent;
import tn.bureauemploi.jobservice.messaging.RecruiterEvent;
import tn.bureauemploi.jobservice.repository.JobCategoryRepository;
import tn.bureauemploi.jobservice.repository.JobOfferRepository;
import tn.bureauemploi.jobservice.repository.RecruiterRepository;
import tn.bureauemploi.jobservice.service.JobService;

/** The life of an offer and the rules of a company, from the controller to the database. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class JobRulesTest {

	@Autowired MockMvc mvc;
	@Autowired JobService service;
	@Autowired RecruiterRepository recruiters;
	@Autowired JobCategoryRepository categories;
	@Autowired JobOfferRepository offers;
	@MockitoBean RabbitTemplate rabbitTemplate;
	@MockitoBean CandidateClient candidates;

	private final UUID sarah = UUID.randomUUID();
	private String companyId;

	@BeforeEach
	void verifiedCompany() throws Exception {
		companyId = id(call("RECRUTEUR", "POST", "/api/recruiters/me", company("TechCorp", "Rue 1")));
		call("ADMIN", "POST", "/api/recruiters/" + companyId + "/verify", null);
	}

	private ResultActions call(String role, String method, String url, String body) throws Exception {
		var request = request(HttpMethod.valueOf(method), url)
				.with(jwt().jwt(j -> j.subject(sarah.toString())).authorities(new SimpleGrantedAuthority("ROLE_" + role)));
		if (body != null) {
			request.contentType(MediaType.APPLICATION_JSON).content(body);
		}
		return mvc.perform(request);
	}

	private static String id(ResultActions answer) throws Exception {
		return JsonPath.read(answer.andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "$.id");
	}

	private String company(String name, String address) {
		return """
				{"firstName":"Sarah","lastName":"B","companyName":"%s","registrationNumber":"RC-%s","companySector":"IT","address":"%s"}
				""".formatted(name, sarah, address);
	}

	private String offer(String contract, double maximum) {
		return """
				{"title":"Java developer","description":"APIs","location":"Tunis","contractType":"%s","salaryMax":%s,"categoryId":"%s",
				 "requiredSkills":[{"skillCode":"JAVA","skillName":"Java","mandatory":true},{"skillCode":"SQL","skillName":"SQL","mandatory":true}]}
				""".formatted(contract, maximum, categories.findAll().get(0).getId());
	}

	private String pendingOffer() throws Exception {
		String id = id(call("RECRUTEUR", "POST", "/api/jobs", offer("CDI", 2500)));
		call("RECRUTEUR", "POST", "/api/jobs/" + id + "/submit", null).andExpect(status().isOk());
		return id;
	}

	private String publishedOffer() throws Exception {
		String id = pendingOffer();
		call("ADMIN", "POST", "/api/jobs/" + id + "/approve", null).andExpect(status().isOk());
		call("RECRUTEUR", "POST", "/api/jobs/" + id + "/publish", null).andExpect(status().isOk())
				.andExpect(jsonPath("$.publishedAt").exists());
		return id;
	}

	@Test
	void theAdminIsToldThatAnOfferIsWaiting() throws Exception {
		pendingOffer();
		verify(rabbitTemplate).convertAndSend(eq("bureau.exchange"), eq("job.offer.submitted"),
				argThat((Object o) -> o instanceof JobOfferSubmittedEvent e && e.eventId() != null
						&& e.jobTitle().equals("Java developer") && e.companyName().equals("TechCorp")));
	}

	@Test
	void anOfferIsSubmittedEvenIfRabbitMqIsStopped() throws Exception {
		doThrow(new AmqpException("stopped")).when(rabbitTemplate)
				.convertAndSend(any(String.class), any(String.class), any(Object.class));
		pendingOffer();
	}

	private void announced(String routingKey, String jobTitle) {
		verify(rabbitTemplate).convertAndSend(eq("bureau.exchange"), eq(routingKey),
				argThat((Object o) -> o instanceof RecruiterEvent e && e.recruiterId().equals(sarah)
						&& e.companyName().equals("TechCorp") && java.util.Objects.equals(e.jobTitle(), jobTitle)));
	}

	/** user-service (MS0) turns these events into notifications. */
	@Test
	void theRecruiterKnowsTheDecisionsOfTheAdmin() throws Exception {
		announced("recruiter.submitted", null);   // for the admin, see verifiedCompany()
		announced("recruiter.verified", null);
		String offerId = publishedOffer();
		announced("job.offer.approved", "Java developer");
		call("ADMIN", "POST", "/api/jobs/" + pendingOffer() + "/reject", "{\"reason\":\"No salary\"}");
		announced("job.offer.rejected", "Java developer");
		offers.findById(UUID.fromString(offerId)).orElseThrow().setDeadline(LocalDate.now().minusDays(1));
		service.expireOffers();
		announced("job.offer.expired", "Java developer");
		call("ADMIN", "POST", "/api/recruiters/" + companyId + "/reject", "{\"reason\":\"Unknown number\"}");
		announced("recruiter.rejected", null);
	}

	private void seen(String offerId, boolean visible) throws Exception {
		call("CANDIDAT", "GET", "/api/jobs/" + offerId, null).andExpect(visible ? status().isOk() : status().isNotFound());
		call("CANDIDAT", "GET", "/api/jobs", null).andExpect(jsonPath("$[?(@.id=='" + offerId + "')]", visible
				? org.hamcrest.Matchers.hasSize(1) : org.hamcrest.Matchers.empty()));
	}

	@Test
	void aNewCompanyNameMustBeVerifiedAgainButNotANewAddress() throws Exception {
		String offerId = publishedOffer();
		call("RECRUTEUR", "PATCH", "/api/recruiters/me", company("TechCorp", "Rue 2"))
				.andExpect(jsonPath("$.verificationStatus").value("VERIFIED"));
		seen(offerId, true);
		call("RECRUTEUR", "PATCH", "/api/recruiters/me", company("Google", "Rue 2"))
				.andExpect(jsonPath("$.verificationStatus").value("PENDING"));
		seen(offerId, false);
	}

	/** The front uses it to find the rating of the company in MS5. */
	@Test
	void anOfferGivesTheIdOfTheRecruiterKnownByTheOtherServices() throws Exception {
		call("CANDIDAT", "GET", "/api/jobs/" + publishedOffer(), null)
				.andExpect(jsonPath("$.recruiterId").value(sarah.toString()));
	}

	@Test
	void theOffersOfABlockedRecruiterAreHiddenUntilTheAccountIsActiveAgain() throws Exception {
		String offerId = publishedOffer();
		recruiters.findByKeycloakUserId(sarah).orElseThrow().setAccountActive(false);
		seen(offerId, false);
		recruiters.findByKeycloakUserId(sarah).orElseThrow().setAccountActive(true);
		seen(offerId, true);
	}

	@Test
	void aRefusalNeedsAReasonAndTheRecruiterSeesIt() throws Exception {
		String offerId = pendingOffer();
		call("ADMIN", "POST", "/api/jobs/" + offerId + "/reject", "{\"reason\":\" \"}").andExpect(status().isBadRequest());
		call("ADMIN", "POST", "/api/jobs/" + offerId + "/reject", "{\"reason\":\"No salary\"}").andExpect(status().isOk());
		call("RECRUTEUR", "GET", "/api/jobs/mine", null).andExpect(jsonPath("$[0].rejectionReason").value("No salary"));

		String url = "/api/recruiters/" + companyId + "/reject";
		call("ADMIN", "POST", url, "{}").andExpect(status().isBadRequest());
		call("ADMIN", "POST", url, "{\"reason\":\"Unknown number\"}").andExpect(status().isOk());
		call("RECRUTEUR", "GET", "/api/recruiters/me", null).andExpect(jsonPath("$.rejectionReason").value("Unknown number"));
		call("RECRUTEUR", "POST", "/api/jobs", offer("CDI", 2500)).andExpect(status().isConflict());
	}

	@Test
	void wrongValuesAreRefusedWithAReadableMessage() throws Exception {
		call("RECRUTEUR", "POST", "/api/jobs", offer("blabla", 2500)).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("contractType: must be chosen in the list"));
		call("RECRUTEUR", "POST", "/api/jobs", offer("CDI", 1e12)).andExpect(status().isBadRequest());
		call("RECRUTEUR", "POST", "/api/jobs", offer("CDI", 2500).replace("Java developer", "x".repeat(151)))
				.andExpect(status().isBadRequest());
		call("CANDIDAT", "GET", "/api/jobs/not-an-id", null).andExpect(status().isBadRequest());
	}

	@Test
	void anOfferExpiresAfterItsDeadline() throws Exception {
		String offerId = publishedOffer();
		var offer = offers.findById(UUID.fromString(offerId)).orElseThrow();
		offer.setDeadline(LocalDate.now());
		assertThat(service.expireOffers()).isZero();
		offer.setDeadline(LocalDate.now().minusDays(1));
		assertThat(service.expireOffers()).isEqualTo(1);
		assertThat(offer.getStatus()).isEqualTo(JobOfferStatus.EXPIRED);
		seen(offerId, false);
	}

	@Test
	void theSkillsOfTheOfferAreComparedWithTheOnesOfTheCandidate() throws Exception {
		String offerId = publishedOffer();
		String mine = "$[?(@.jobId=='" + offerId + "')]";
		when(candidates.mySkills()).thenReturn(List.of(new CandidateSkill(new Skill("java "))));
		call("CANDIDAT", "GET", "/api/jobs/matches", null).andExpect(status().isOk())
				.andExpect(jsonPath(mine + ".matched[0]").value("Java"))
				.andExpect(jsonPath(mine + ".missing[0]").value("SQL"));

		when(candidates.mySkills()).thenThrow(mock(FeignException.NotFound.class));   // no dossier yet
		call("CANDIDAT", "GET", "/api/jobs/matches", null).andExpect(jsonPath("$").isEmpty());
		call("RECRUTEUR", "GET", "/api/jobs/matches", null).andExpect(status().isForbidden());
	}
}
