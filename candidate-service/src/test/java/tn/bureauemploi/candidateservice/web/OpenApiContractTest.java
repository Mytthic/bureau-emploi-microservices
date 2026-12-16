package tn.bureauemploi.candidateservice.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OpenApiContractTest {

    @Autowired
    MockMvc mvc;

    @Test
    void openApiContractExposesAllMs1EndpointsAndSecurityScheme() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("MS1 - Candidate Service"))
                .andExpect(jsonPath("$.components.securitySchemes.bearer-jwt").exists())
                .andExpect(jsonPath("$.paths['/api/candidates/me'].post").exists())
                .andExpect(jsonPath("$.paths['/api/candidates/me'].get").exists())
                .andExpect(jsonPath("$.paths['/api/candidates/me'].patch").exists())
                .andExpect(jsonPath("$.paths['/api/candidates/me/cvs'].post").exists())
                .andExpect(jsonPath("$.paths['/api/candidates/me/cvs/{id}/primary'].patch").exists())
                .andExpect(jsonPath("$.paths['/api/candidates/me/diplomas'].post").exists())
                .andExpect(jsonPath("$.paths['/api/candidates/me/experiences'].post").exists())
                .andExpect(jsonPath("$.paths['/api/skills'].get").exists())
                .andExpect(jsonPath("$.paths['/api/candidates/me/skills'].post").exists())
                .andExpect(jsonPath("$.paths['/api/candidates/me/preferences'].put").exists())
                .andExpect(jsonPath("$.paths['/api/candidates/me/completion'].get").exists());
    }
}
