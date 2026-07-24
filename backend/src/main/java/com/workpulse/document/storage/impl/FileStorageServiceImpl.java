package com.workpulse.document.storage.impl;

import com.workpulse.common.exception.FileStorageException;
import com.workpulse.document.storage.FileStorageService;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.*;
import java.util.UUID;

@Service
public class FileStorageServiceImpl implements FileStorageService {

    private static final Path UPLOAD_PATH =
            Paths.get("uploads/documents");

    @Override
    public String store(MultipartFile file) {

        try {

            Files.createDirectories(UPLOAD_PATH);

            String originalFileName = file.getOriginalFilename();

            String extension = "";

            if (originalFileName != null && originalFileName.contains(".")) {
                extension = originalFileName.substring(originalFileName.lastIndexOf("."));
            }

            String storedFileName =
                    UUID.randomUUID() + extension;

            Path target = UPLOAD_PATH.resolve(storedFileName);

            Files.copy(
                    file.getInputStream(),
                    target,
                    StandardCopyOption.REPLACE_EXISTING
            );

            return storedFileName;

        } catch (IOException e) {
            throw new FileStorageException("Failed to store file.", e);
        }
    }

    @Override
    public Resource load(String storedFileName) {

        try {

            Path file = UPLOAD_PATH.resolve(storedFileName);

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

            Files.deleteIfExists(
                    UPLOAD_PATH.resolve(storedFileName)
            );

        } catch (IOException e) {
            throw new FileStorageException("Failed to delete file.", e);
        }
    }

}