package com.workpulse.document.storage.impl;

import com.workpulse.common.exception.FileStorageException;
import com.workpulse.document.storage.DocumentFileValidator;
import com.workpulse.document.storage.FileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.IOException;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "s3")
public class S3FileStorageServiceImpl implements FileStorageService {

    private final S3Client s3Client;

    @Value("${app.storage.s3.bucket}")
    private String bucket;

    @Override
    public String store(MultipartFile file) {

        String contentType = DocumentFileValidator.detectContentType(file);
        String extension = extensionOf(file.getOriginalFilename());
        String storedFileName = UUID.randomUUID() + "." + extension;

        try {
            PutObjectRequest request = PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(storedFileName)
                    .contentType(contentType)
                    .contentLength(file.getSize())
                    .build();

            s3Client.putObject(request, RequestBody.fromInputStream(file.getInputStream(), file.getSize()));
            return storedFileName;
        } catch (IOException | SdkException e) {
            throw new FileStorageException("Failed to store file in private object storage.", e);
        }
    }

    @Override
    public Resource load(String storedFileName) {

        validateStoredFileName(storedFileName);

        try {
            GetObjectRequest request = GetObjectRequest.builder()
                    .bucket(bucket)
                    .key(storedFileName)
                    .build();

            ResponseBytes<GetObjectResponse> response = s3Client.getObjectAsBytes(request);
            return new ByteArrayResource(response.asByteArray()) {
                @Override
                public String getFilename() {
                    return storedFileName;
                }
            };
        } catch (SdkException e) {
            if (e instanceof S3Exception s3Exception && s3Exception.statusCode() == 404) {
                throw new FileStorageException("File not found.", e);
            }
            throw new FileStorageException("Failed to load file from private object storage.", e);
        }
    }

    @Override
    public void delete(String storedFileName) {

        validateStoredFileName(storedFileName);

        try {
            s3Client.deleteObject(DeleteObjectRequest.builder()
                    .bucket(bucket)
                    .key(storedFileName)
                    .build());
        } catch (SdkException e) {
            throw new FileStorageException("Failed to delete file from private object storage.", e);
        }
    }

    private String extensionOf(String originalFileName) {

        if (originalFileName == null || originalFileName.lastIndexOf('.') < 0) {
            throw new FileStorageException("The file must have a supported extension.");
        }

        return originalFileName.substring(originalFileName.lastIndexOf('.') + 1)
                .toLowerCase(Locale.ROOT);
    }

    private void validateStoredFileName(String storedFileName) {

        if (storedFileName == null
                || !storedFileName.matches("[0-9a-fA-F-]{36}\\.[A-Za-z0-9]{1,10}")) {
            throw new FileStorageException("Invalid stored file name.");
        }
    }

}