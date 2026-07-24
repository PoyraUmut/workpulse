package com.workpulse.document.dto.request;

import com.workpulse.document.enums.DocumentCategory;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record UploadDocumentRequest(

        @NotNull
        UUID employeeId,

        @NotNull
        DocumentCategory category

) {
}