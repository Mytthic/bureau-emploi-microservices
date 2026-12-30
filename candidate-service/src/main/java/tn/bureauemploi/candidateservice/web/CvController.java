package tn.bureauemploi.candidateservice.web;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import tn.bureauemploi.candidateservice.dto.CandidateDtos.CvResponse;
import tn.bureauemploi.candidateservice.service.CvService;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static tn.bureauemploi.candidateservice.security.SecurityUtils.currentUserId;

@RestController
@RequestMapping("/api/candidates/me/cvs")
@RequiredArgsConstructor
@Tag(name = "CV du candidat")
public class CvController {

    private final CvService service;

    @GetMapping
    public List<CvResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return service.list(currentUserId(jwt));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public CvResponse upload(@AuthenticationPrincipal Jwt jwt, @RequestParam("file") MultipartFile file) {
        return service.upload(currentUserId(jwt), file);
    }

    @PatchMapping("/{id}/primary")
    public CvResponse setPrimary(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return service.setPrimary(currentUserId(jwt), id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        service.delete(currentUserId(jwt), id);
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return asDownload(service.download(currentUserId(jwt), id));
    }

    static ResponseEntity<Resource> asDownload(CvService.DownloadedCv cv) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(cv.fileName(), StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(cv.resource());
    }
}
