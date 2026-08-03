package com.workpulse.document.controller;

import com.workpulse.common.dto.PageResponse;
import com.workpulse.document.dto.request.UploadDocumentRequest;
import com.workpulse.document.dto.response.DocumentResponse;
import com.workpulse.document.service.DocumentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public DocumentResponse upload(
            @RequestPart("file") MultipartFile file,
            @Valid @RequestPart("request") UploadDocumentRequest request
    ) {
        return documentService.upload(file, request);
    }

    @GetMapping
    public PageResponse<DocumentResponse> findAll(
            @ParameterObject Pageable pageable
    ) {

        return PageResponse.from(
                documentService.findAll(pageable)
        );
    }

    @GetMapping("/{id}")
    public DocumentResponse findById(
            @PathVariable UUID id
    ) {
        return documentService.findById(id);
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(
            @PathVariable UUID id
    ) {

        Resource resource = documentService.download(id);

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(resource.getFilename())
                                .build()
                                .toString()
                )
                .body(resource);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable UUID id
    ) {

        documentService.delete(id);

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/employee/{employeeId}")
    public PageResponse<DocumentResponse> findAllByEmployee(
            @PathVariable UUID employeeId,
            @ParameterObject Pageable pageable
    ) {

        return PageResponse.from(
                documentService.findAllByEmployee(
                        employeeId,
                        pageable
                )
        );
    }

}