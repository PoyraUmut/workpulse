package com.workpulse.document.storage;

import com.workpulse.common.exception.FileStorageException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

public final class DocumentFileValidator {

    private DocumentFileValidator() {
    }

    public static String detectContentType(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new FileStorageException("An empty file cannot be stored.");
        }

        String originalFileName = file.getOriginalFilename();

        if (originalFileName == null || !originalFileName.contains(".")) {
            throw new FileStorageException("The file must have a supported extension.");
        }

        String extension = originalFileName.substring(originalFileName.lastIndexOf('.') + 1)
                .toLowerCase(Locale.ROOT);

        try {
            byte[] content = file.getBytes();
            String detectedExtension = detectExtension(content);

            if (detectedExtension == null || !matchesExtension(extension, detectedExtension)) {
                throw new FileStorageException("The file content does not match a supported document type.");
            }

            return switch (detectedExtension) {
                case "pdf" -> "application/pdf";
                case "png" -> "image/png";
                case "jpg" -> "image/jpeg";
                case "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
                case "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
                case "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation";
                default -> throw new FileStorageException("Unsupported document type.");
            };
        } catch (IOException e) {
            throw new FileStorageException("Failed to inspect uploaded file.", e);
        }
    }

    private static String detectExtension(byte[] content) {

        if (startsWith(content, new byte[]{'%', 'P', 'D', 'F', '-'})) {
            return "pdf";
        }

        if (startsWith(content, new byte[]{
                (byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10
        })) {
            return "png";
        }

        if (startsWith(content, new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF})) {
            return "jpg";
        }

        if (startsWith(content, new byte[]{'P', 'K', 3, 4})) {
            String archiveEntries = new String(content, StandardCharsets.ISO_8859_1);

            if (archiveEntries.contains("[Content_Types].xml")
                    && archiveEntries.contains("word/document.xml")) {
                return "docx";
            }

            if (archiveEntries.contains("[Content_Types].xml")
                    && archiveEntries.contains("xl/workbook.xml")) {
                return "xlsx";
            }

            if (archiveEntries.contains("[Content_Types].xml")
                    && archiveEntries.contains("ppt/presentation.xml")) {
                return "pptx";
            }
        }

        return null;
    }

    private static boolean startsWith(byte[] content, byte[] signature) {

        if (content.length < signature.length) {
            return false;
        }

        for (int i = 0; i < signature.length; i++) {
            if (content[i] != signature[i]) {
                return false;
            }
        }

        return true;
    }

    private static boolean matchesExtension(String supplied, String detected) {

        return detected.equals(supplied)
                || (detected.equals("jpg") && supplied.equals("jpeg"));
    }

}
