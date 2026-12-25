package com.workpulse.document.storage.impl;

import com.workpulse.common.exception.FileStorageException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import software.amazon.awssdk.auth.credentials.AnonymousCredentialsProvider;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.DeleteBucketRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class S3CompatibleStorageIntegrationTest {

    @Test
    void shouldStoreLoadDeleteAndKeepObjectsPrivateAgainstS3CompatibleStore() throws Exception {
        String endpoint = System.getenv("S3_TEST_ENDPOINT");
        String accessKey = System.getenv("S3_TEST_ACCESS_KEY");
        String secretKey = System.getenv("S3_TEST_SECRET_KEY");
        assumeTrue(endpoint != null && accessKey != null && secretKey != null);

        String bucket = "workpulse-test-" + UUID.randomUUID().toString().replace("-", "");
        S3Client client = createClient(endpoint, accessKey, secretKey);
        S3Client anonymousClient = S3Client.builder()
                .endpointOverride(URI.create(endpoint))
                .region(Region.US_EAST_1)
                .credentialsProvider(AnonymousCredentialsProvider.create())
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build())
                .build();

        boolean bucketCreated = false;
        String storedFileName = null;
        try {
            client.createBucket(CreateBucketRequest.builder().bucket(bucket).build());
            bucketCreated = true;

            S3FileStorageServiceImpl storage = new S3FileStorageServiceImpl(client);
            ReflectionTestUtils.setField(storage, "bucket", bucket);
            byte[] content = "%PDF-1.7\nWorkPulse private document test".getBytes(StandardCharsets.UTF_8);
            MockMultipartFile file = new MockMultipartFile(
                    "file",
                    "employee-contract.pdf",
                    "application/pdf",
                    content
            );

            storedFileName = storage.store(file);
            String objectKey = storedFileName;
            assertTrue(objectKey.matches("[0-9a-fA-F-]{36}\\.pdf"));
            assertArrayEquals(content, storage.load(objectKey).getInputStream().readAllBytes());
            assertThrows(S3Exception.class, () -> anonymousClient.getObjectAsBytes(
                    GetObjectRequest.builder().bucket(bucket).key(objectKey).build()
            ));

            storage.delete(objectKey);
            assertThrows(FileStorageException.class, () -> storage.load(objectKey));
        } finally {
            try {
                if (bucketCreated) {
                    if (storedFileName != null) {
                        client.deleteObject(software.amazon.awssdk.services.s3.model.DeleteObjectRequest.builder()
                                .bucket(bucket).key(storedFileName).build());
                    }
                    client.deleteBucket(DeleteBucketRequest.builder().bucket(bucket).build());
                }
            } finally {
                anonymousClient.close();
                client.close();
            }
        }
    }

    private S3Client createClient(String endpoint, String accessKey, String secretKey) {
        return S3Client.builder()
                .endpointOverride(URI.create(endpoint))
                .region(Region.US_EAST_1)
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey)))
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build())
                .build();
    }
}
