package tn.bureauemploi.candidateservice.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;
import tn.bureauemploi.candidateservice.exception.BadRequestException;
import tn.bureauemploi.candidateservice.exception.ResourceNotFoundException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class FileStorageServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void storeLoadAndDeleteValidPdf() throws IOException {
        FileStorageService storage = new FileStorageService(tempDir.toString());
        MockMultipartFile file = new MockMultipartFile("file", "cv.pdf", "application/pdf", "%PDF-1.7 test".getBytes());

        String key = storage.store(file);
        assertTrue(key.endsWith(".pdf"));
        assertTrue(Files.exists(tempDir.resolve(key)));

        Resource loaded = storage.load(key);
        assertTrue(loaded.exists());

        storage.delete(key);
        assertFalse(Files.exists(tempDir.resolve(key)));
    }

    @Test
    void acceptsRealWordFilesAndRejectsRenamedOnes() throws IOException {
        FileStorageService storage = new FileStorageService(tempDir.toString());
        byte[] docx = {'P', 'K', 3, 4, 0};
        byte[] doc = {(byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0, 0};

        assertTrue(storage.store(new MockMultipartFile("file", "cv.docx", null, docx)).endsWith(".docx"));
        assertTrue(storage.store(new MockMultipartFile("file", "cv.DOC", null, doc)).endsWith(".doc"));
        for (String name : new String[] {"cv.pdf", "cv.doc"}) {
            MockMultipartFile renamed = new MockMultipartFile("file", name, "application/pdf", docx);
            assertThrows(BadRequestException.class, () -> storage.store(renamed));
        }
    }

    @Test
    void rejectsEmptyOrDisallowedFilesAndMissingKeys() throws IOException {
        FileStorageService storage = new FileStorageService(tempDir.toString());
        MockMultipartFile empty = new MockMultipartFile("file", "cv.pdf", "application/pdf", new byte[0]);
        MockMultipartFile exe = new MockMultipartFile("file", "script.exe", "application/octet-stream", "x".getBytes());

        assertThrows(BadRequestException.class, () -> storage.store(empty));
        assertThrows(BadRequestException.class, () -> storage.store(exe));
        assertThrows(ResourceNotFoundException.class, () -> storage.load("missing.pdf"));
        assertThrows(ResourceNotFoundException.class, () -> storage.load("../outside.pdf"));
    }
}
