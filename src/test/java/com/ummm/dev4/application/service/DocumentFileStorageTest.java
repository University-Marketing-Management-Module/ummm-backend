package com.ummm.dev4.application.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

// Tests the file saving: allowed types, random names and safe paths.
class DocumentFileStorageTest {

    // A throw-away folder that JUnit creates and deletes for each test.
    @TempDir
    Path tempDir;

    private DocumentFileStorage storage;

    @BeforeEach
    void setUp() {
        storage = new DocumentFileStorage(tempDir.toString());
    }

    // The first bytes of a real PDF start with "%PDF".
    private static byte[] pdfBytes() {
        return "%PDF-1.4 test".getBytes(StandardCharsets.UTF_8);
    }

    // The saved file gets a random name; the dangerous folder part of the
    // original name is dropped.
    @Test
    void storesPdfUnderRandomName() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "../../evil name.pdf", "application/pdf", pdfBytes());

        DocumentFileStorage.Stored stored = storage.store(5L, file);

        assertEquals("application/pdf", stored.contentType());
        assertEquals("evil name.pdf", stored.originalName());
        assertTrue(stored.path().startsWith("5/"));
        assertTrue(stored.path().endsWith(".pdf"));
        assertTrue(Files.exists(tempDir.resolve(stored.path())));
        assertArrayEquals(pdfBytes(), storage.load(stored.path()).getInputStream().readAllBytes());
    }

    // A text file named ".pdf" is refused: the real content is checked.
    @Test
    void detectsTypeFromContentNotFromClaimedType() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.pdf", "application/pdf", "just some text".getBytes(StandardCharsets.UTF_8));

        ResponseStatusException ex =
                assertThrows(ResponseStatusException.class, () -> storage.store(5L, file));
        assertEquals(400, ex.getStatusCode().value());
    }

    // PNG and JPEG files are accepted.
    @Test
    void acceptsPngAndJpeg() {
        byte[] png = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        byte[] jpg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0, 0, 0};

        assertEquals("image/png",
                storage.store(1L, new MockMultipartFile("file", "a.png", "image/png", png)).contentType());
        assertEquals("image/jpeg",
                storage.store(1L, new MockMultipartFile("file", "a.jpg", "image/jpeg", jpg)).contentType());
    }

    // An empty upload is refused.
    @Test
    void rejectsEmptyFile() {
        MockMultipartFile file = new MockMultipartFile("file", "a.pdf", "application/pdf", new byte[0]);

        ResponseStatusException ex =
                assertThrows(ResponseStatusException.class, () -> storage.store(5L, file));
        assertEquals(400, ex.getStatusCode().value());
    }

    // A path that tries to leave the upload folder gives 404.
    @Test
    void loadNeverLeavesUploadFolder() {
        ResponseStatusException ex =
                assertThrows(ResponseStatusException.class, () -> storage.load("../outside.txt"));
        assertEquals(404, ex.getStatusCode().value());
    }

    // Deleting removes the file from disk.
    @Test
    void deleteRemovesFile() {
        DocumentFileStorage.Stored stored = storage.store(
                2L, new MockMultipartFile("file", "a.pdf", "application/pdf", pdfBytes()));

        storage.deleteQuietly(stored.path());

        assertFalse(Files.exists(tempDir.resolve(stored.path())));
    }
}