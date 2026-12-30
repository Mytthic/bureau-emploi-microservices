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
import java.nio.charset.StandardCharsets;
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
            throw new BadRequestException("The file is empty.");
        }
        String original = StringUtils.cleanPath(Objects.requireNonNullElse(file.getOriginalFilename(), ""));
        String ext = StringUtils.getFilenameExtension(original);
        if (ext == null || !ALLOWED_EXTENSIONS.contains(ext.toLowerCase(Locale.ROOT))) {
            throw new BadRequestException("This format is not accepted (PDF, DOC or DOCX only).");
        }
        checkContent(file, ext.toLowerCase(Locale.ROOT));
        String key = UUID.randomUUID() + "." + ext.toLowerCase(Locale.ROOT);
        Path target = root.resolve(key).normalize();
        if (!target.startsWith(root)) {
            throw new BadRequestException("The file name is not valid.");
        }
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("Échec d'enregistrement du fichier", e);
        }
        return key;
    }

    /** L'extension ne prouve rien : le début du fichier doit être celui d'un vrai PDF, DOC ou DOCX. */
    private static void checkContent(MultipartFile file, String ext) {
        byte[] start;
        try (InputStream in = file.getInputStream()) {
            start = in.readNBytes(1024);
        } catch (IOException e) {
            throw new UncheckedIOException("Échec de lecture du fichier", e);
        }
        String text = new String(start, StandardCharsets.ISO_8859_1);
        boolean real = switch (ext) {
            case "pdf" -> text.contains("%PDF-"); // quelques octets avant l'en-tête sont tolérés
            case "docx" -> text.startsWith("PK\u0003\u0004"); // archive zip
            default -> text.startsWith("\u00D0\u00CF\u0011\u00E0"); // ancien format Word
        };
        if (!real) {
            throw new BadRequestException("This file is not a real " + ext.toUpperCase(Locale.ROOT) + " document.");
        }
    }

    public Resource load(String storageKey) {
        Path path = root.resolve(storageKey).normalize();
        if (!path.startsWith(root) || !Files.exists(path)) {
            throw new ResourceNotFoundException("File not found.");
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
