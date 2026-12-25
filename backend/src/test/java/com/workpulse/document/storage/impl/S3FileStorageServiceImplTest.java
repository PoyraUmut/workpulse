package com.workpulse.document.storage.impl;

import com.workpulse.common.exception.FileStorageException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class S3FileStorageServiceImplTest {

    private S3Client s3Client;
    private S3FileStorageServiceImpl storageService;

    @BeforeEach
    void setUp() {
        s3Client = mock(S3Client.class);
        storageService = new S3FileStorageServiceImpl(s3Client);
        ReflectionTestUtils.setField(storageService, "bucket", "workpulse-documents");
    }

    @Test
    void store_shouldUploadValidatedContentWithDetectedType() throws Exception {
        MultipartFile file = mock(MultipartFile.class);
        byte[] content = "%PDF-1.7 test".getBytes(StandardCharsets.US_ASCII);
        when(file.isEmpty()).thenReturn(false);
        when(file.getOriginalFilename()).thenReturn("report.pdf");
        when(file.getBytes()).thenReturn(content);
        when(file.getInputStream()).thenReturn(new ByteArrayInputStream(content));
        when(file.getSize()).thenReturn((long) content.length);

        String storedName = storageService.store(file);

        assertTrue(storedName.matches("[0-9a-fA-F-]{36}\\.pdf"));
        verify(s3Client).putObject(any(PutObjectRequest.class), any(software.amazon.awssdk.core.sync.RequestBody.class));
    }

    @Test
    void store_shouldRejectContentMismatchBeforeCallingS3() throws Exception {
        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(false);
        when(file.getOriginalFilename()).thenReturn("report.pdf");
        when(file.getBytes()).thenReturn("not a pdf".getBytes(StandardCharsets.US_ASCII));

        assertThrows(FileStorageException.class, () -> storageService.store(file));
    }

    @Test
    void store_shouldWrapClientTransportFailure() throws Exception {
        MultipartFile file = mock(MultipartFile.class);
        byte[] content = "%PDF-1.7 test".getBytes(StandardCharsets.US_ASCII);
        when(file.isEmpty()).thenReturn(false);
        when(file.getOriginalFilename()).thenReturn("report.pdf");
        when(file.getBytes()).thenReturn(content);
        when(file.getInputStream()).thenReturn(new ByteArrayInputStream(content));
        when(file.getSize()).thenReturn((long) content.length);
        when(s3Client.putObject(any(PutObjectRequest.class), any(software.amazon.awssdk.core.sync.RequestBody.class)))
                .thenThrow(SdkClientException.create("connection failed"));

        assertThrows(FileStorageException.class, () -> storageService.store(file));
    }

    @Test
    void load_shouldReturnStoredBytes() {
        String storedName = UUID.randomUUID() + ".pdf";
        byte[] content = "%PDF-1.7 test".getBytes(StandardCharsets.US_ASCII);
        when(s3Client.getObjectAsBytes(any(GetObjectRequest.class)))
                .thenReturn(ResponseBytes.fromByteArray(GetObjectResponse.builder().build(), content));

        Resource resource = storageService.load(storedName);

        assertArrayEquals(content, read(resource));
    }

    @Test
    void load_shouldRejectPathTraversalBeforeCallingS3() {
        assertThrows(FileStorageException.class, () -> storageService.load("../../application.properties"));
        verifyNoInteractions(s3Client);
    }

    @Test
    void delete_shouldSendDeleteRequest() {
        String storedName = UUID.randomUUID() + ".pdf";

        storageService.delete(storedName);

        verify(s3Client).deleteObject(any(DeleteObjectRequest.class));
    }

    @Test
    void delete_shouldRejectPathTraversalBeforeCallingS3() {
        assertThrows(FileStorageException.class, () -> storageService.delete("../../application.properties"));
        verifyNoInteractions(s3Client);
    }

    @Test
    void load_shouldWrapClientTransportFailure() {
        String storedName = UUID.randomUUID() + ".pdf";
        when(s3Client.getObjectAsBytes(any(GetObjectRequest.class)))
                .thenThrow(SdkClientException.create("connection failed"));

        assertThrows(FileStorageException.class, () -> storageService.load(storedName));
    }

    @Test
    void delete_shouldWrapClientTransportFailure() {
        String storedName = UUID.randomUUID() + ".pdf";
        when(s3Client.deleteObject(any(DeleteObjectRequest.class)))
                .thenThrow(SdkClientException.create("connection failed"));

        assertThrows(FileStorageException.class, () -> storageService.delete(storedName));
    }


    @Test
    void store_shouldUseConfiguredPrivateBucketAndDetectedMetadata() throws Exception {
        MultipartFile file = mock(MultipartFile.class);
        byte[] content = "%PDF-1.7 test".getBytes(StandardCharsets.US_ASCII);
        when(file.isEmpty()).thenReturn(false);
        when(file.getOriginalFilename()).thenReturn("report.pdf");
        when(file.getBytes()).thenReturn(content);
        when(file.getInputStream()).thenReturn(new ByteArrayInputStream(content));
        when(file.getSize()).thenReturn((long) content.length);

        storageService.store(file);

        verify(s3Client).putObject(org.mockito.ArgumentMatchers.<PutObjectRequest>argThat(request ->
                request.bucket().equals("workpulse-documents")
                        && request.contentType().equals("application/pdf")
                        && request.contentLength().equals((long) content.length)
                        && request.key().matches("[0-9a-fA-F-]{36}\\.pdf")
        ), any(software.amazon.awssdk.core.sync.RequestBody.class));
    }

    @Test
    void load_shouldUseConfiguredPrivateBucketAndRequestedObjectKey() {
        String storedName = UUID.randomUUID() + ".pdf";
        byte[] content = "%PDF-1.7 test".getBytes(StandardCharsets.US_ASCII);
        when(s3Client.getObjectAsBytes(any(GetObjectRequest.class)))
                .thenReturn(ResponseBytes.fromByteArray(GetObjectResponse.builder().build(), content));

        storageService.load(storedName);

        verify(s3Client).getObjectAsBytes(org.mockito.ArgumentMatchers.<GetObjectRequest>argThat(request ->
                request.bucket().equals("workpulse-documents")
                        && request.key().equals(storedName)
        ));
    }

    @Test
    void load_shouldTranslateMissingObjectIntoStorageException() {
        String storedName = UUID.randomUUID() + ".pdf";
        when(s3Client.getObjectAsBytes(any(GetObjectRequest.class)))
                .thenThrow(software.amazon.awssdk.services.s3.model.NoSuchKeyException.builder()
                        .statusCode(404)
                        .message("The specified key does not exist.")
                        .build());

        assertThrows(FileStorageException.class, () -> storageService.load(storedName));
    }

    @Test
    void delete_shouldUseConfiguredPrivateBucketAndRequestedObjectKey() {
        String storedName = UUID.randomUUID() + ".pdf";

        storageService.delete(storedName);

        verify(s3Client).deleteObject(org.mockito.ArgumentMatchers.<DeleteObjectRequest>argThat(request ->
                request.bucket().equals("workpulse-documents")
                        && request.key().equals(storedName)
        ));
    }

    @Test
    void store_shouldNotContactS3WhenFileValidationFails() throws Exception {
        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(false);
        when(file.getOriginalFilename()).thenReturn("report.pdf");
        when(file.getBytes()).thenReturn("not a pdf".getBytes(StandardCharsets.US_ASCII));

        assertThrows(FileStorageException.class, () -> storageService.store(file));
        verifyNoInteractions(s3Client);
    }

    private byte[] read(Resource resource) {
        try {
            return resource.getInputStream().readAllBytes();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

}