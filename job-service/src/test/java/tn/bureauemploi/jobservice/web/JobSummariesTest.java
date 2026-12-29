package tn.bureauemploi.jobservice.web;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.jobservice.entity.JobCategory;
import tn.bureauemploi.jobservice.entity.JobOffer;
import tn.bureauemploi.jobservice.entity.JobOfferStatus;
import tn.bureauemploi.jobservice.entity.Recruiter;
import tn.bureauemploi.jobservice.entity.VerificationStatus;
import tn.bureauemploi.jobservice.repository.JobCategoryRepository;
import tn.bureauemploi.jobservice.repository.JobOfferRepository;
import tn.bureauemploi.jobservice.repository.RecruiterRepository;

/** GET /api/jobs/summaries: what application-service and the frontend ask about an offer. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class JobSummariesTest {

	@Autowired MockMvc mvc;
	@Autowired RecruiterRepository recruiters;
	@Autowired JobCategoryRepository categories;
	@Autowired JobOfferRepository offers;

	private Recruiter sarah;
	private JobCategory category;

	@BeforeEach
	void companyAndCategory() {
		sarah = new Recruiter();
		sarah.setKeycloakUserId(UUID.randomUUID());
		sarah.setFirstName("Sarah");
		sarah.setLastName("B");
		sarah.setCompanyName("TechSolutions");
		sarah.setRegistrationNumber(UUID.randomUUID().toString());
		sarah.setCompanySector("IT");
		sarah.setAddress("Tunis");
		sarah.setVerificationStatus(VerificationStatus.VERIFIED);
		recruiters.save(sarah);
		category = new JobCategory();
		category.setName(UUID.randomUUID().toString());
		category.setDescription("test");
		categories.save(category);
	}

	private UUID offer(JobOfferStatus status, LocalDate deadline) {
		JobOffer offer = new JobOffer();
		offer.setTitle("Java developer");
		offer.setDescription("test");
		offer.setLocation("Tunis");
		offer.setContractType("CDI");
		offer.setDeadline(deadline);
		offer.setStatus(status);
		offer.setRecruiter(sarah);
		offer.setCategory(category);
		return offers.save(offer).getId();
	}

	private ResultActions ask(UUID id) throws Exception {
		return mvc.perform(get("/api/jobs/summaries").param("ids", id.toString())
				.with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CANDIDAT"))));
	}

	@Test
	void aPublishedOfferIsOpenAndBelongsToItsRecruiter() throws Exception {
		ask(offer(JobOfferStatus.PUBLISHED, LocalDate.now()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0].title").value("Java developer"))
			.andExpect(jsonPath("$[0].companyName").value("TechSolutions"))
			.andExpect(jsonPath("$[0].recruiterId").value(sarah.getKeycloakUserId().toString()))
			.andExpect(jsonPath("$[0].open").value(true));
	}

	@Test
	void aClosedOrPastOfferKeepsItsTitleButIsNotOpen() throws Exception {
		ask(offer(JobOfferStatus.CLOSED, null))
			.andExpect(jsonPath("$[0].title").value("Java developer"))
			.andExpect(jsonPath("$[0].open").value(false));
		ask(offer(JobOfferStatus.PUBLISHED, LocalDate.now().minusDays(1)))
			.andExpect(jsonPath("$[0].open").value(false));
	}

	@Test
	void aDraftIsNotShown() throws Exception {
		ask(offer(JobOfferStatus.DRAFT, null))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(0));
	}

	@Test
	void needsALogin() throws Exception {
		mvc.perform(get("/api/jobs/summaries").param("ids", UUID.randomUUID().toString()))
			.andExpect(status().isUnauthorized());
	}
}
