package tn.bureauemploi.candidateservice.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import tn.bureauemploi.candidateservice.exception.BadRequestException;
import tn.bureauemploi.candidateservice.exception.ResourceNotFoundException;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Stockage des CV hors base SQL ; seule la clé générée (storageKey) est enregistrée en base. */
@Service
public class FileStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "doc", "docx");
    private final Path root;

    public FileStorageService(@Value("${app.storage.location}") String location) throws IOException {
        this.root = Paths.get(location).toAbsolutePath().normalize();
        Files.createDirectories(root);
    }

    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Le fichier est vide.");
        }
        String original = StringUtils.cleanPath(Objects.requireNonNullElse(file.getOriginalFilename(), ""));
        String ext = StringUtils.getFilenameExtension(original);
        if (ext == null || !ALLOWED_EXTENSIONS.contains(ext.toLowerCase(Locale.ROOT))) {
            throw new BadRequestException("Format non autorisé (PDF, DOC ou DOCX uniquement).");
        }
        String key = UUID.randomUUID() + "." + ext.toLowerCase(Locale.ROOT);
        Path target = root.resolve(key).normalize();
        if (!target.startsWith(root)) {
            throw new BadRequestException("Nom de fichier invalide.");
        }
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("Échec d'enregistrement du fichier", e);
        }
        return key;
    }

    public Resource load(String storageKey) {
        Path path = root.resolve(storageKey).normalize();
        if (!path.startsWith(root) || !Files.exists(path)) {
            throw new ResourceNotFoundException("Fichier introuvable.");
        }
        return new FileSystemResource(path);
    }

    public void delete(String storageKey) {
        try {
            Path path = root.resolve(storageKey).normalize();
            if (path.startsWith(root)) {
                Files.deleteIfExists(path);
            }
        } catch (IOException ignored) {
            // le fichier orphelin sera nettoyé par une tâche de maintenance
        }
    }
}
