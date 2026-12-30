package tn.bureauemploi.applicationservice.client;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Replaces MS1 (candidate-service) in the tests: every CV exists and is a small PDF. */
@Component
@ConditionalOnProperty(name = "ms3.job-service.mode", havingValue = "static", matchIfMissing = true)
public class StaticDossierCvClient implements DossierCvClient {

	@Override
	public DossierCv read(UUID cvId) {
		return new DossierCv("dossier-cv.pdf", "%PDF-1.4 simulated".getBytes(StandardCharsets.US_ASCII));
	}
}
