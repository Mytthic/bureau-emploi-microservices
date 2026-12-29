package tn.bureauemploi.trainingservice;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import feign.FeignException;
import feign.Request;
import feign.Response;
import tn.bureauemploi.trainingservice.client.CandidateClient;
import tn.bureauemploi.trainingservice.client.RemoteCandidateDirectory;
import tn.bureauemploi.trainingservice.exception.ConflictException;
import tn.bureauemploi.trainingservice.exception.ServiceUnavailableException;
import tn.bureauemploi.trainingservice.security.CurrentUser;

/** What an enrollment does with each answer of candidate-service (MS1). */
class RemoteCandidateDirectoryTest {

	private final CandidateClient client = mock(CandidateClient.class);
	private final RemoteCandidateDirectory directory = new RemoteCandidateDirectory(client);
	private final CurrentUser ahmed = new CurrentUser(UUID.randomUUID(), "Ahmed Candidat", false);

	@Test
	void aCandidateWithADossierCanEnroll() {
		when(client.myProfile()).thenReturn(Map.of("fullName", "Ahmed Candidat"));
		assertThatCode(() -> directory.requireProfile(ahmed)).doesNotThrowAnyException();
	}

	@Test
	void aCandidateWithoutDossierIsRefused() {
		when(client.myProfile()).thenThrow(answer(404));
		assertThatThrownBy(() -> directory.requireProfile(ahmed))
				.isInstanceOf(ConflictException.class).hasMessageContaining("dossier first");
	}

	@Test
	void nobodyEnrollsWhenCandidateServiceIsStopped() {
		when(client.myProfile()).thenThrow(answer(503));
		assertThatThrownBy(() -> directory.requireProfile(ahmed)).isInstanceOf(ServiceUnavailableException.class);
	}

	private static FeignException answer(int status) {
		Request request = Request.create(Request.HttpMethod.GET, "/api/candidates/me", Map.of(), null,
				StandardCharsets.UTF_8, null);
		return FeignException.errorStatus("myProfile",
				Response.builder().status(status).request(request).headers(Map.of()).build());
	}
}
