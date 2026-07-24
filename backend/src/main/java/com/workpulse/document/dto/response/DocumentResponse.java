package com.workpulse.document.dto.response;

import com.workpulse.document.enums.DocumentCategory;

import java.time.LocalDateTime;
import java.util.UUID;

public record DocumentResponse(

        UUID id,

        String fileName,

        String fileType,

        Long fileSize,

        DocumentCategory category,

        UUID employeeId,

        String employeeName,

        LocalDateTime createdAt

) {
}