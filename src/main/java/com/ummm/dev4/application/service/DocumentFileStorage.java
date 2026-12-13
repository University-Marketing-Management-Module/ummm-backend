package com.ummm.dev4.application.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

// Saves uploaded documents on disk and reads them back.
// Files are stored under a random name, so the applicant's file name is never used in a path.
@Component
public class DocumentFileStorage {

    static final long MAX_BYTES = 10L * 1024 * 1024;

    // What was saved. path is relative to the upload folder.
    public record Stored(String path, String originalName, String contentType, long size) {
    }

    private final Path root;

    public DocumentFileStorage(@Value("${ummm.upload-dir:${user.home}/ummm-uploads}") String uploadDir) {
        this.root = Path.of(uploadDir).toAbsolutePath().normalize();
    }

    // Checks the file (size, real type) and saves it.
    public Stored store(Long applicationId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw bad("Please choose a file to upload.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw bad("The file is too large. The maximum size is 10 MB.");
        }

        try {
            String type;
            String extension;
            try (InputStream in = file.getInputStream()) {
                byte[] head = in.readNBytes(8);
                if (startsWith(head, 0x25, 0x50, 0x44, 0x46)) {            // %PDF
                    type = "application/pdf";
                    extension = ".pdf";
                } else if (startsWith(head, 0xFF, 0xD8, 0xFF)) {           // JPEG
                    type = "image/jpeg";
                    extension = ".jpg";
                } else if (startsWith(head, 0x89, 0x50, 0x4E, 0x47)) {     // PNG
                    type = "image/png";
                    extension = ".png";
                } else {
                    throw bad("Only PDF, JPG or PNG files are allowed.");
                }
            }

            Path folder = root.resolve(String.valueOf(applicationId));
            Files.createDirectories(folder);
            String storedName = UUID.randomUUID() + extension;
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, folder.resolve(storedName));
            }

            return new Stored(applicationId + "/" + storedName, safeName(file.getOriginalFilename()),
                    type, file.getSize());
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "The file could not be saved. Please try again.");
        }
    }

    // Opens a saved file.
    public Resource load(String storagePath) {
        Path file = resolve(storagePath);
        if (!Files.isRegularFile(file)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "The file is no longer available.");
        }
        return new FileSystemResource(file);
    }

    // Removes a saved file. A failure here is ignored: the database is already correct.
    public void deleteQuietly(String storagePath) {
        if (storagePath == null) {
            return;
        }
        try {
            Files.deleteIfExists(resolve(storagePath));
        } catch (IOException | RuntimeException ignored) {
            // nothing more to do
        }
    }

    // Never leaves the upload folder.
    private Path resolve(String storagePath) {
        Path file = root.resolve(storagePath).normalize();
        if (!file.startsWith(root)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "The file is no longer available.");
        }
        return file;
    }

    private static boolean startsWith(byte[] head, int... expected) {
        if (head.length < expected.length) {
            return false;
        }
        for (int i = 0; i < expected.length; i++) {
            if ((head[i] & 0xFF) != expected[i]) {
                return false;
            }
        }
        return true;
    }

    // Keeps only the file name (no folders) and limits its length.
    private static String safeName(String original) {
        String name = original == null ? null : StringUtils.getFilename(StringUtils.cleanPath(original));
        if (name == null || name.isBlank()) {
            return "document";
        }
        return name.length() > 200 ? name.substring(name.length() - 200) : name;
    }

    private static ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}