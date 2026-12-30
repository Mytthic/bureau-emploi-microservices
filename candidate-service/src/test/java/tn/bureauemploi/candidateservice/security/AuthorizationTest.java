package tn.bureauemploi.candidateservice.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tn.bureauemploi.candidateservice.service.CandidateService;
import tn.bureauemploi.candidateservice.service.CvService;
import tn.bureauemploi.candidateservice.service.SkillService;
import tn.bureauemploi.candidateservice.web.CandidateController;
import tn.bureauemploi.candidateservice.web.CandidateLookupController;
import tn.bureauemploi.candidateservice.web.CvController;
import tn.bureauemploi.candidateservice.web.InternalCandidateController;
import tn.bureauemploi.candidateservice.web.SkillController;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({CandidateController.class, CandidateLookupController.class, CvController.class,
        InternalCandidateController.class, SkillController.class})
@Import(SecurityConfig.class)
class AuthorizationTest {

    @Autowired MockMvc mvc;
    @MockitoBean CandidateService candidateService;
    @MockitoBean CvService cvService;
    @MockitoBean SkillService skillService;
    @MockitoBean JwtDecoder jwtDecoder;

    private static RequestPostProcessor as(String role) {
        return jwt().jwt(j -> j.subject(UUID.randomUUID().toString()).claim("preferred_username", role.toLowerCase()))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Test
    void anonymousIsRejected() throws Exception {
        mvc.perform(get("/api/candidates/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/candidates")).andExpect(status().isUnauthorized());
    }

    @Test
    void recruiterCannotUseCandidateSpace() throws Exception {
        mvc.perform(get("/api/candidates/me").with(as("RECRUTEUR"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/candidates/me/cvs").with(as("RECRUTEUR"))).andExpect(status().isForbidden());
    }

    @Test
    void candidateCanReadOwnProfileAndCvs() throws Exception {
        mvc.perform(get("/api/candidates/me").with(as("CANDIDAT"))).andExpect(status().isOk());
        mvc.perform(get("/api/candidates/me/cvs").with(as("CANDIDAT"))).andExpect(status().isOk());
    }

    @Test
    void candidateCannotReadOtherCandidatesOrListAll() throws Exception {
        mvc.perform(get("/api/candidates").with(as("CANDIDAT"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/candidates/" + UUID.randomUUID()).with(as("CANDIDAT")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/candidates/" + UUID.randomUUID() + "/profile").with(as("CANDIDAT")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/candidates/" + UUID.randomUUID() + "/cv").with(as("CANDIDAT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void recruiterMediationAgentAndAdminCanReadCandidateSummariesAndProfiles() throws Exception {
        UUID id = UUID.randomUUID();
        mvc.perform(get("/api/candidates").with(as("RECRUTEUR"))).andExpect(status().isOk());
        mvc.perform(get("/api/candidates/" + id).with(as("RECRUTEUR"))).andExpect(status().isOk());
        mvc.perform(get("/api/candidates/" + id + "/profile").with(as("RECRUTEUR"))).andExpect(status().isOk());
        mvc.perform(get("/api/candidates/" + id).with(as("AGENT_MEDIATION"))).andExpect(status().isOk());
        mvc.perform(get("/api/candidates/" + id).with(as("ADMIN"))).andExpect(status().isOk());
    }

    @Test
    void nonGetRequestsOnCandidateLookupAreForbidden() throws Exception {
        mvc.perform(post("/api/candidates").with(as("RECRUTEUR"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void aCandidateAddsASkillByItsName() throws Exception {
        mvc.perform(post("/api/candidates/me/skills").with(as("CANDIDAT")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Kotlin\",\"level\":\"BEGINNER\"}")).andExpect(status().isCreated());
        mvc.perform(post("/api/candidates/me/skills").with(as("CANDIDAT")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"123\",\"level\":\"BEGINNER\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/candidates/me/skills").with(as("RECRUTEUR")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Kotlin\",\"level\":\"BEGINNER\"}")).andExpect(status().isForbidden());
    }

    @Test
    void internalApiIsReservedToServiceAccountsAndAdmin() throws Exception {
        UUID candidateId = UUID.randomUUID();
        UUID cvId = UUID.randomUUID();
        String ownershipUrl = "/api/internal/candidates/" + candidateId + "/cvs/" + cvId + "/ownership";
        mvc.perform(get(ownershipUrl).with(as("CANDIDAT"))).andExpect(status().isForbidden());
        mvc.perform(get(ownershipUrl).with(as("RECRUTEUR"))).andExpect(status().isForbidden());
        mvc.perform(get(ownershipUrl).with(as("SERVICE"))).andExpect(status().isOk());
        mvc.perform(get("/api/internal/candidates/" + candidateId).with(as("SERVICE"))).andExpect(status().isOk());
        mvc.perform(get("/api/internal/candidates/" + candidateId).with(as("ADMIN"))).andExpect(status().isOk());
    }

    @Test
    void invalidProfileIsRejectedWithFieldErrors() throws Exception {
        mvc.perform(post("/api/candidates/me").with(as("CANDIDAT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"\",\"lastName\":\"Ben Ali\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.firstName").exists());
    }

    @Test
    void skillCatalogueIsPublicLikeInTheGateway() throws Exception {
        mvc.perform(get("/api/skills")).andExpect(status().isOk());
        mvc.perform(get("/api/skills/" + UUID.randomUUID())).andExpect(status().isOk());
    }
}
