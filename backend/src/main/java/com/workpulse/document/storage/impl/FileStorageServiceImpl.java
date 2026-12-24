package com.workpulse.document.storage.impl;

import com.workpulse.common.exception.FileStorageException;
import com.workpulse.document.storage.DocumentFileValidator;
import com.workpulse.document.storage.FileStorageService;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.*;
import java.util.Locale;
import java.util.UUID;

@Service
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "local", matchIfMissing = true)
public class FileStorageServiceImpl implements FileStorageService {

    private static final Path UPLOAD_PATH =
            Paths.get("uploads/documents").toAbsolutePath().normalize();

    @Override
    public String store(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new FileStorageException("An empty file cannot be stored.");
        }

        try {
            DocumentFileValidator.detectContentType(file);
            Files.createDirectories(UPLOAD_PATH);

            String originalFileName = file.getOriginalFilename();
            String extension = "";

            if (originalFileName != null && originalFileName.lastIndexOf('.') >= 0) {
                String candidate = originalFileName.substring(originalFileName.lastIndexOf('.'));
                if (candidate.matches("\\.[A-Za-z0-9]{1,10}")) {
                    extension = candidate.toLowerCase(Locale.ROOT);
                }
            }

            String storedFileName = UUID.randomUUID() + extension;
            Path target = resolveStoredFile(storedFileName);

            Files.copy(file.getInputStream(), target);

            return storedFileName;
        } catch (IOException e) {
            throw new FileStorageException("Failed to store file.", e);
        }
    }

    @Override
    public Resource load(String storedFileName) {

        try {
            Path file = resolveStoredFile(storedFileName);

            if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
                throw new FileStorageException("File not found.");
            }

            Resource resource = new UrlResource(file.toUri());

            if (!resource.exists() || !resource.isReadable()) {
                throw new FileStorageException("File not found.");
            }

            return resource;
        } catch (MalformedURLException e) {
            throw new FileStorageException("Failed to load file.", e);
        }
    }

    @Override
    public void delete(String storedFileName) {

        try {
            Files.deleteIfExists(resolveStoredFile(storedFileName));
        } catch (IOException e) {
            throw new FileStorageException("Failed to delete file.", e);
        }
    }

    private Path resolveStoredFile(String storedFileName) {
        if (storedFileName == null
                || !storedFileName.matches("[0-9a-fA-F-]{36}(\\.[A-Za-z0-9]{1,10})?")) {
            throw new FileStorageException("Invalid stored file name.");
        }

        Path file = UPLOAD_PATH.resolve(storedFileName).normalize();

        if (!file.startsWith(UPLOAD_PATH) || file.equals(UPLOAD_PATH)) {
            throw new FileStorageException("Invalid stored file path.");
        }

        return file;
    }
}