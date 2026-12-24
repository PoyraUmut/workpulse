package com.workpulse.document.storage.impl;

import com.workpulse.common.exception.FileStorageException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FileStorageServiceImplTest {

    @Mock
    private MultipartFile multipartFile;

    private final FileStorageServiceImpl fileStorageService = new FileStorageServiceImpl();

    @Test
    void store_shouldReturnGeneratedFileName_whenFileCanBeStored() throws IOException {
        when(multipartFile.isEmpty()).thenReturn(false);
        when(multipartFile.getOriginalFilename()).thenReturn("report.pdf");
        when(multipartFile.getInputStream()).thenReturn(new ByteArrayInputStream(new byte[0]));

        try (MockedStatic<Files> files = mockStatic(Files.class)) {
            files.when(() -> Files.createDirectories(any(Path.class))).thenReturn(Path.of("uploads/documents"));
            files.when(() -> Files.copy(any(InputStream.class), any(Path.class))).thenReturn(0L);

            String storedFileName = fileStorageService.store(multipartFile);

            assertTrue(storedFileName.matches("[0-9a-fA-F-]{36}\\.pdf"));
        }
    }

    @Test
    void store_shouldThrowFileStorageException_whenInputStreamCannotBeRead() throws IOException {
        when(multipartFile.isEmpty()).thenReturn(false);
        when(multipartFile.getInputStream()).thenThrow(new IOException("read error"));

        assertThrows(FileStorageException.class, () -> fileStorageService.store(multipartFile));
    }

    @Test
    void store_shouldRejectEmptyFiles() {
        when(multipartFile.isEmpty()).thenReturn(true);

        assertThrows(FileStorageException.class, () -> fileStorageService.store(multipartFile));
    }

    @Test
    void load_shouldThrowFileStorageException_whenFileDoesNotExist() {
        assertThrows(FileStorageException.class, () -> fileStorageService.load(UUID.randomUUID() + ".pdf"));
    }

    @Test
    void load_shouldRejectPathTraversal() {
        assertThrows(FileStorageException.class, () -> fileStorageService.load("../../application.properties"));
    }

    @Test
    void delete_shouldComplete_whenFileDoesNotExist() {
        fileStorageService.delete(UUID.randomUUID() + ".pdf");
    }

    @Test
    void delete_shouldRejectPathTraversal() {
        assertThrows(FileStorageException.class, () -> fileStorageService.delete("../../application.properties"));
    }
}