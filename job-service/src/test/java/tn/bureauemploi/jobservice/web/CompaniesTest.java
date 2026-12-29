package tn.bureauemploi.jobservice.web;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import tn.bureauemploi.jobservice.entity.Recruiter;
import tn.bureauemploi.jobservice.entity.VerificationStatus;
import tn.bureauemploi.jobservice.repository.RecruiterRepository;

/** GET /api/recruiters/companies: the list used by the other services to show company names. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CompaniesTest {

	@Autowired MockMvc mvc;
	@Autowired RecruiterRepository recruiters;

	private UUID company(String name, VerificationStatus status) {
		Recruiter r = new Recruiter();
		r.setKeycloakUserId(UUID.randomUUID());
		r.setFirstName("Sarah");
		r.setLastName("B");
		r.setCompanyName(name);
		r.setRegistrationNumber(UUID.randomUUID().toString());
		r.setCompanySector("IT");
		r.setAddress("Tunis");
		r.setVerificationStatus(status);
		return recruiters.save(r).getKeycloakUserId();
	}

	@Test
	void onlyVerifiedCompaniesSortedByNameWithoutPrivateData() throws Exception {
		company("Zeta", VerificationStatus.VERIFIED);
		UUID alpha = company("Alpha", VerificationStatus.VERIFIED);
		company("Waiting", VerificationStatus.PENDING);
		company("Refused", VerificationStatus.REJECTED);

		mvc.perform(get("/api/recruiters/companies")
				.with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CANDIDAT"))))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(2))
			.andExpect(jsonPath("$[0].companyName").value("Alpha"))
			.andExpect(jsonPath("$[0].recruiterId").value(alpha.toString()))
			.andExpect(jsonPath("$[1].companyName").value("Zeta"))
			.andExpect(jsonPath("$[0].registrationNumber").doesNotExist())
			.andExpect(jsonPath("$[0].address").doesNotExist());
	}

	@Test
	void needsALogin() throws Exception {
		mvc.perform(get("/api/recruiters/companies")).andExpect(status().isUnauthorized());
	}
}
