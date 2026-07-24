package com.workpulse.document.service;

import com.workpulse.document.dto.request.UploadDocumentRequest;
import com.workpulse.document.dto.response.DocumentResponse;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

public interface DocumentService {

    DocumentResponse upload(
            MultipartFile file,
            UploadDocumentRequest request
    );

    Page<DocumentResponse> findAll(Pageable pageable);

    DocumentResponse findById(UUID id);

    Resource download(UUID id);

    void delete(UUID id);

    Page<DocumentResponse> findAllByEmployee(
            UUID employeeId,
            Pageable pageable
    );

}