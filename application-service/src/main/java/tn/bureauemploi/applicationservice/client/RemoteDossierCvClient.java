package tn.bureauemploi.applicationservice.client;

import java.util.UUID;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import tn.bureauemploi.applicationservice.exception.InvalidRequestException;
import tn.bureauemploi.applicationservice.exception.ServiceUnavailableException;

/** Asks the real MS1 (candidate-service). */
@Component
@ConditionalOnProperty(name = "ms3.job-service.mode", havingValue = "remote")
public class RemoteDossierCvClient implements DossierCvClient {

	private final CandidateServiceApi candidateService;

	public RemoteDossierCvClient(CandidateServiceApi candidateService) {
		this.candidateService = candidateService;
	}

	@Override
	public DossierCv read(UUID cvId) {
		try {
			ResponseEntity<byte[]> file = candidateService.downloadMyCv(cvId);
			return new DossierCv(file.getHeaders().getContentDisposition().getFilename(), file.getBody());
		} catch (FeignException.NotFound e) {
			throw new InvalidRequestException("This CV is not in your dossier.");
		} catch (FeignException | CallNotPermittedException e) {
			throw new ServiceUnavailableException("Your dossier is not available. Try again later, or upload a PDF.", e);
		}
	}
}
