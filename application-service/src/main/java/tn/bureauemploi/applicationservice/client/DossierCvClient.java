package tn.bureauemploi.applicationservice.client;

import java.util.UUID;

/**
 * The CVs of the candidate's dossier, kept by MS1 (candidate-service).
 * RemoteDossierCvClient asks candidate-service; StaticDossierCvClient is for the tests.
 */
public interface DossierCvClient {

	record DossierCv(String fileName, byte[] data) {
	}

	/** The file of one CV of the logged-in candidate. 400 if it is not in their dossier. */
	DossierCv read(UUID cvId);
}
