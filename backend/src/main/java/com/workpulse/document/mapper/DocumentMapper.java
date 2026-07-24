package com.workpulse.document.mapper;

import com.workpulse.document.dto.response.DocumentResponse;
import com.workpulse.document.entity.Document;

public class DocumentMapper {

    private DocumentMapper() {
    }

    public static DocumentResponse toResponse(Document document) {

        return new DocumentResponse(
                document.getId(),
                document.getFileName(),
                document.getFileType(),
                document.getFileSize(),
                document.getCategory(),
                document.getEmployee().getId(),
                document.getEmployee().getFullName(),
                document.getCreatedAt()
        );
    }

}