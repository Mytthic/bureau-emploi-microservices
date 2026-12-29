package tn.bureauemploi.candidateservice.web;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import tn.bureauemploi.candidateservice.entity.Candidate;
import tn.bureauemploi.candidateservice.repository.CandidateRepository;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Les noms donnés aux autres services et au front, à la place des identifiants. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CandidateNamesTest {

    @Autowired MockMvc mvc;
    @Autowired CandidateRepository candidates;

    private final UUID ahmed = UUID.randomUUID();
    private final UUID salma = UUID.randomUUID();

    @BeforeEach
    void twoCandidates() {
        save(ahmed, "Ahmed", "Ben Ali", "Tunis");
        save(salma, "Salma", "Trabelsi", null);
    }

    private void save(UUID keycloakId, String firstName, String lastName, String city) {
        Candidate c = new Candidate();
        c.setKeycloakUserId(keycloakId);
        c.setFirstName(firstName);
        c.setLastName(lastName);
        c.setCity(city);
        c.setPhone("20123456");
        candidates.saveAndFlush(c);
    }

    private ResultActions as(String role, String url, Object... values) throws Exception {
        return mvc.perform(get(url, values).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role))));
    }

    @Test
    void givesTheNameButNeitherThePhoneNorTheInternalId() throws Exception {
        as("AGENT_MEDIATION", "/api/candidates/names?ids={a},{b}", ahmed, UUID.randomUUID())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))   // l'inconnu est absent
                .andExpect(jsonPath("$[0].userId").value(ahmed.toString()))
                .andExpect(jsonPath("$[0].fullName").value("Ahmed Ben Ali"))
                .andExpect(jsonPath("$[0].phone").doesNotExist())
                .andExpect(jsonPath("$[0].id").doesNotExist());
    }

    @Test
    void searchesInBothOrdersWithoutCaringAboutCapitals() throws Exception {
        for (String text : new String[] {"ahm", "BEN ALI", "ahmed ben", "ben ali ahmed"}) {
            as("CANDIDAT", "/api/candidates/search?name={t}", text)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].fullName").value("Ahmed Ben Ali"));
        }
    }

    @Test
    void searchCannotListEverybody() throws Exception {
        as("RECRUTEUR", "/api/candidates/search?name={t}", "a").andExpect(status().isBadRequest());
        as("RECRUTEUR", "/api/candidates/search?name={t}", "%%").andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void security() throws Exception {
        mvc.perform(get("/api/candidates/names?ids=" + ahmed)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/candidates/search?name=ahmed")).andExpect(status().isUnauthorized());
        as("FORMATEUR", "/api/candidates/search?name=ahmed").andExpect(status().isForbidden());
    }
}
