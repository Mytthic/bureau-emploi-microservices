package tn.bureauemploi.applicationservice.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import tn.bureauemploi.applicationservice.client.DossierCvClient;
import tn.bureauemploi.applicationservice.entity.Application;
import tn.bureauemploi.applicationservice.entity.ApplicationCv;
import tn.bureauemploi.applicationservice.exception.InvalidRequestException;
import tn.bureauemploi.applicationservice.repository.ApplicationCvRepository;

/**
 * Checks and stores the CV (PDF) sent by the candidate.
 * A file is accepted only if it really is a PDF (it starts with "%PDF-") and is at most 5 MB.
 */
@Service
public class CvFileService {

	/** 5 MB (the same limit is set for uploads in config-repo/application-service.yml). */
	public static final long MAX_SIZE = 5L * 1024 * 1024;
	private static final byte[] PDF_MAGIC = "%PDF-".getBytes(StandardCharsets.US_ASCII);

	private final ApplicationCvRepository cvRepository;
	private final DossierCvClient dossierCvClient;

	public CvFileService(ApplicationCvRepository cvRepository, DossierCvClient dossierCvClient) {
		this.dossierCvClient = dossierCvClient;
		this.cvRepository = cvRepository;
	}

	/** A checked PDF, ready to be stored. */
	public record CvFile(String fileName, byte[] data, String sha256) {
	}

	/** Reads and checks the uploaded file. Throws 400 if it is missing, too big or not a PDF. */
	public CvFile read(MultipartFile file) {
		if (file == null || file.isEmpty()) {
			throw new InvalidRequestException("The CV file is required (PDF).");
		}
		if (file.getSize() > MAX_SIZE) {
			throw new InvalidRequestException("The CV is too large: 5 MB maximum.");
		}
		byte[] data;
		try {
			data = file.getBytes();
		} catch (IOException e) {
			throw new InvalidRequestException("The CV file could not be read.");
		}
		return checked(file.getOriginalFilename(), data);
	}

	/** A CV of the dossier (MS1): copied here, so it stays the same even if the candidate deletes it there. */
	public CvFile readFromDossier(UUID dossierCvId) {
		DossierCvClient.DossierCv cv = dossierCvClient.read(dossierCvId);
		return checked(cv.fileName(), cv.data());
	}

	private static CvFile checked(String fileName, byte[] data) {
		if (data == null || !startsWithPdfMagic(data)) {
			throw new InvalidRequestException("The CV must be a PDF file.");
		}
		return new CvFile(cleanFileName(fileName), data, sha256(data));
	}

	/**
	 * Stores the file as THE CV of the application (replaces the previous one if any)
	 * and updates the application: cvId, cvFileName and the frozen reference submittedCvRef.
	 */
	public void attach(Application application, CvFile file) {
		ApplicationCv cv = cvRepository.findByApplicationId(application.getId())
				.orElseGet(() -> new ApplicationCv(application.getCvId(), application));
		cv.setFile(file.fileName(), "application/pdf", file.data(), file.sha256());
		cvRepository.save(cv);
		application.setCvId(cv.getId());
		application.setCvFileName(file.fileName());
		application.setSubmittedCvRef(reference(cv.getId(), file.sha256()));
	}

	/** Frozen reference of a submitted CV: its id + its fingerprint, e.g. ms3-cv:3f2a...:sha256:9b1c... */
	public static String reference(UUID cvId, String sha256) {
		return "ms3-cv:" + cvId + ":sha256:" + sha256;
	}

	private static boolean startsWithPdfMagic(byte[] data) {
		if (data.length < PDF_MAGIC.length) {
			return false;
		}
		for (int i = 0; i < PDF_MAGIC.length; i++) {
			if (data[i] != PDF_MAGIC[i]) {
				return false;
			}
		}
		return true;
	}

	/** Keeps only the file name (no folders), at most 255 characters, always ending with .pdf */
	private static String cleanFileName(String original) {
		String name = original == null ? "" : original.replace('\\', '/');
		name = name.substring(name.lastIndexOf('/') + 1).replaceAll("[\\r\\n\"]", "").trim();
		if (name.isEmpty()) {
			name = "cv.pdf";
		}
		if (!name.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
			name = name + ".pdf";
		}
		return name.length() > 255 ? name.substring(name.length() - 255) : name;
	}

	private static String sha256(byte[] data) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException("SHA-256 not available", e);
		}
	}
}
