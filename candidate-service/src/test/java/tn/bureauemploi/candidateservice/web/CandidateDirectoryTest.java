package tn.bureauemploi.candidateservice.web;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import tn.bureauemploi.candidateservice.dto.CandidateDtos.CandidateRequest;
import tn.bureauemploi.candidateservice.dto.CandidateDtos.CandidateSkillRequest;
import tn.bureauemploi.candidateservice.dto.CandidateDtos.CandidateUpdateRequest;
import tn.bureauemploi.candidateservice.entity.SkillLevel;
import tn.bureauemploi.candidateservice.service.CandidateService;
import tn.bureauemploi.candidateservice.service.CvService;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Annuaire et dossier vus par un recruteur, du contrôleur jusqu'à la base. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CandidateDirectoryTest {

    @Autowired MockMvc mvc;
    @Autowired CandidateService service;
    @Autowired CvService cvs;

    private final UUID salma = UUID.randomUUID();
    private final String salmaOnly = "$[?(@.firstName == 'Salma-Directory')]";

    @BeforeEach
    void aCandidateWithOneSkill() {
        service.create(salma, new CandidateRequest("Salma-Directory", "Trabelsi", "20123456", "Tunis", "Master"));
        service.addSkill(salma, new CandidateSkillRequest("Java", SkillLevel.ADVANCED, 2));
    }

    private ResultActions as(String role, UUID user, String url, Object... values) throws Exception {
        return mvc.perform(get(url, values).with(jwt().jwt(j -> j.subject(user.toString()))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role))));
    }

    private ResultActions as(String role, String url, Object... values) throws Exception {
        return as(role, UUID.randomUUID(), url, values);
    }

    @Test
    void theDirectoryGivesTheSkills() throws Exception {
        as("RECRUTEUR", "/api/candidates").andExpect(status().isOk())
                .andExpect(jsonPath(salmaOnly + ".skills[0]").value("Java"));
    }

    @Test
    void aHiddenCandidateIsHiddenFromTheRecruitersOnly() throws Exception {
        service.update(salma, new CandidateUpdateRequest(null, null, null, null, null, false));

        as("RECRUTEUR", "/api/candidates").andExpect(jsonPath(salmaOnly).isEmpty());
        as("AGENT_MEDIATION", "/api/candidates").andExpect(jsonPath(salmaOnly).isNotEmpty());
        // elle a postulé : l'entreprise ouvre quand même son dossier
        as("RECRUTEUR", "/api/candidates/{id}/profile", salma).andExpect(status().isOk());
    }

    @Test
    void theDossierAndTheCvOpenWithTheIdOfAnApplication() throws Exception {
        as("RECRUTEUR", "/api/candidates/{id}/cv", salma).andExpect(status().isNotFound());
        cvs.upload(salma, new MockMultipartFile("file", "salma.pdf", "application/pdf", "%PDF-1.4 x".getBytes()));

        as("RECRUTEUR", "/api/candidates/{id}/profile", salma).andExpect(status().isOk())
                .andExpect(jsonPath("$.candidate.city").value("Tunis"))
                .andExpect(jsonPath("$.candidate.phone").doesNotExist())
                .andExpect(jsonPath("$.primaryCv.fileName").value("salma.pdf"));
        as("RECRUTEUR", "/api/candidates/{id}/cv", salma).andExpect(status().isOk())
                .andExpect(content().bytes("%PDF-1.4 x".getBytes()));
        as("FORMATEUR", "/api/candidates/{id}/cv", salma).andExpect(status().isForbidden());
    }

    @Test
    void theCandidateSeesTheirOwnDossierLikeARecruiter() throws Exception {
        as("CANDIDAT", salma, "/api/candidates/me/profile").andExpect(status().isOk())
                .andExpect(jsonPath("$.skills[0].skill.name").value("Java"));
        as("RECRUTEUR", "/api/candidates/me/profile").andExpect(status().isForbidden());
    }
}
