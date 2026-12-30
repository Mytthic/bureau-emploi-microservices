package tn.bureauemploi.candidateservice.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tn.bureauemploi.candidateservice.dto.CandidateDtos.CvResponse;
import tn.bureauemploi.candidateservice.exception.BadRequestException;
import tn.bureauemploi.candidateservice.exception.ConflictException;
import tn.bureauemploi.candidateservice.exception.GlobalExceptionHandler;
import tn.bureauemploi.candidateservice.exception.ResourceNotFoundException;
import tn.bureauemploi.candidateservice.security.SecurityConfig;
import tn.bureauemploi.candidateservice.service.CandidateService;
import tn.bureauemploi.candidateservice.service.CvService;
import tn.bureauemploi.candidateservice.service.SkillService;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({CandidateController.class, CvController.class, CandidateLookupController.class, SkillController.class})
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class ValidationAndErrorHandlingTest {

    @Autowired MockMvc mvc;
    @MockitoBean CandidateService candidateService;
    @MockitoBean CvService cvService;
    @MockitoBean SkillService skillService;
    @MockitoBean JwtDecoder jwtDecoder;

    private static RequestPostProcessor asCandidate(UUID userId) {
        return jwt().jwt(j -> j.subject(userId.toString()))
                .authorities(new SimpleGrantedAuthority("ROLE_CANDIDAT"));
    }

    @Test
    void patchRejectsWhitespaceOnlyNames() throws Exception {
        mvc.perform(patch("/api/candidates/me").with(asCandidate(UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.firstName").exists());
    }

    @Test
    void diplomaRejectsOutOfRangeYear() throws Exception {
        mvc.perform(post("/api/candidates/me/diplomas").with(asCandidate(UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Licence\",\"institution\":\"FST\",\"graduationYear\":1900}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.graduationYear").exists());
    }

    @Test
    void phoneAndEducationLevelMustBeReal() throws Exception {
        for (String body : new String[] {"{\"phone\":\"hello abc\"}", "{\"phone\":\"123\"}", "{\"educationLevel\":\"Wizard\"}"}) {
            mvc.perform(patch("/api/candidates/me").with(asCandidate(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        for (String body : new String[] {"{\"phone\":\"+216 20 123 456\"}", "{\"phone\":\"\"}", "{\"educationLevel\":\"Bachelor\"}"}) {
            mvc.perform(patch("/api/candidates/me").with(asCandidate(UUID.randomUUID()))
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isOk());
        }
    }

    @Test
    void experienceCannotStartInTheFuture() throws Exception {
        mvc.perform(post("/api/candidates/me/experiences").with(asCandidate(UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"position\":\"Dev\",\"company\":\"ACME\",\"startDate\":\"2090-01-01\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.startDate").exists());
    }

    @Test
    void preferencesRejectInvalidContractTypeEnum() throws Exception {
        mvc.perform(put("/api/candidates/me/preferences").with(asCandidate(UUID.randomUUID()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"desiredPosition\":\"Dev Java\",\"contractType\":\"INVALID\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void invalidUuidPathReturnsBadRequest() throws Exception {
        mvc.perform(get("/api/candidates/not-a-uuid").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void conflictAndNotFoundReturnProblemDetailStatuses() throws Exception {
        UUID kid = UUID.randomUUID();
        when(candidateService.create(any(), any())).thenThrow(new ConflictException("Déjà existant"));
        mvc.perform(post("/api/candidates/me").with(asCandidate(kid))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Ahmed\",\"lastName\":\"Ben Ali\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Déjà existant"));

        when(candidateService.getMe(kid)).thenThrow(new ResourceNotFoundException("Introuvable"));
        mvc.perform(get("/api/candidates/me").with(asCandidate(kid)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Introuvable"));
    }

    @Test
    void cvUploadAndDownloadHandleValidAndInvalidFiles() throws Exception {
        UUID kid = UUID.randomUUID();
        UUID cvId = UUID.randomUUID();
        MockMultipartFile pdf = new MockMultipartFile("file", "cv-ahmed.pdf", "application/pdf", "hello".getBytes());
        when(cvService.upload(any(), any()))
                .thenReturn(new CvResponse(cvId, "cv-ahmed.pdf", true, LocalDateTime.now()));

        mvc.perform(multipart("/api/candidates/me/cvs").file(pdf).with(asCandidate(kid)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fileName").value("cv-ahmed.pdf"))
                .andExpect(jsonPath("$.isPrimary").value(true));

        when(cvService.upload(any(), any())).thenThrow(new BadRequestException("Format non autorisé"));
        MockMultipartFile exe = new MockMultipartFile("file", "bad.exe", "application/octet-stream", "x".getBytes());
        mvc.perform(multipart("/api/candidates/me/cvs").file(exe).with(asCandidate(kid)))
                .andExpect(status().isBadRequest());

        when(cvService.download(kid, cvId))
                .thenReturn(new CvService.DownloadedCv("CV_Élodie.pdf", new ByteArrayResource("data".getBytes())));
        mvc.perform(get("/api/candidates/me/cvs/" + cvId + "/download").with(asCandidate(kid)))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("attachment")));
    }
}
