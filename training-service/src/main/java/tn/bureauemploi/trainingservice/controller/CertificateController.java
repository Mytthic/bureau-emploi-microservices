package tn.bureauemploi.trainingservice.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import tn.bureauemploi.trainingservice.dto.CertificateFile;
import tn.bureauemploi.trainingservice.dto.CertificateResponse;
import tn.bureauemploi.trainingservice.dto.VerificationResponse;
import tn.bureauemploi.trainingservice.security.CurrentUser;
import tn.bureauemploi.trainingservice.service.CertificateService;

@RestController
@RequestMapping("/api/certificates")
@Tag(name = "5. Certificates")
public class CertificateController {

	private final CertificateService service;

	public CertificateController(CertificateService service) {
		this.service = service;
	}

	@Operation(summary = "CANDIDAT: my certificates")
	@PreAuthorize("hasRole('CANDIDAT')")
	@GetMapping("/me")
	public List<CertificateResponse> mine(Authentication auth) {
		return service.findMine(CurrentUser.of(auth).id());
	}

	@Operation(summary = "Owner, trainer or ADMIN: download the PDF")
	@GetMapping("/{id}/download")
	public ResponseEntity<byte[]> download(@PathVariable UUID id, Authentication auth) {
		CertificateFile file = service.download(id, CurrentUser.of(auth));
		return ResponseEntity.ok()
				.contentType(MediaType.APPLICATION_PDF)
				.header(HttpHeaders.CONTENT_DISPOSITION,
						ContentDisposition.attachment().filename(file.fileName()).build().toString())
				.body(file.content());
	}

	@Operation(summary = "Any logged-in user: check that a certificate is real")
	@GetMapping("/verify/{code}")
	public VerificationResponse verify(@PathVariable String code) {
		return service.verify(code);
	}
}
