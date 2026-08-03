package com.workpulse.document.service.impl;

import com.workpulse.audit.enums.AuditAction;
import com.workpulse.audit.enums.AuditModule;
import com.workpulse.audit.service.AuditLogService;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.common.security.TenantService;
import com.workpulse.document.dto.request.UploadDocumentRequest;
import com.workpulse.document.dto.response.DocumentResponse;
import com.workpulse.document.entity.Document;
import com.workpulse.document.mapper.DocumentMapper;
import com.workpulse.document.repository.DocumentRepository;
import com.workpulse.document.service.DocumentService;
import com.workpulse.document.storage.FileStorageService;
import com.workpulse.employee.entity.Employee;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.organization.entity.Organization;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentServiceImpl implements DocumentService {

    private final DocumentRepository documentRepository;
    private final EmployeeRepository employeeRepository;
    private final TenantService tenantService;
    private final FileStorageService fileStorageService;
    private final AuditLogService auditLogService;

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','MANAGER')")
    public DocumentResponse upload(
            MultipartFile file,
            UploadDocumentRequest request
    ) {

        log.info(
                "Uploading document for employee: {}",
                request.employeeId()
        );

        Employee employee = getEmployee(request.employeeId());

        Organization organization = tenantService.getCurrentOrganization();

        String storedFileName = fileStorageService.store(file);

        Document document = new Document();

        document.setFileName(file.getOriginalFilename());
        document.setStoredFileName(storedFileName);
        document.setFileType(file.getContentType());
        document.setFileSize(file.getSize());
        document.setStoragePath("uploads/documents/" + storedFileName);
        document.setCategory(request.category());
        document.setEmployee(employee);
        document.setOrganization(organization);

        Document savedDocument = documentRepository.save(document);

        auditLogService.log(
                AuditModule.DOCUMENT,
                AuditAction.UPLOAD,
                savedDocument.getId(),
                "Document uploaded: " + savedDocument.getFileName()
        );

        log.info(
                "Document uploaded successfully. Id: {}",
                savedDocument.getId()
        );

        return DocumentMapper.toResponse(savedDocument);
    }

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','MANAGER')")
    public Page<DocumentResponse> findAll(Pageable pageable) {

        log.info(
                "Fetching documents. Page: {}, Size: {}",
                pageable.getPageNumber(),
                pageable.getPageSize()
        );

        return documentRepository
                .findAllByOrganizationId(
                        tenantService.getOrganizationId(),
                        pageable
                )
                .map(DocumentMapper::toResponse);
    }

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','MANAGER')")
    public DocumentResponse findById(UUID id) {

        log.info("Fetching document. Id: {}", id);

        return DocumentMapper.toResponse(getDocument(id));
    }

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','MANAGER')")
    public Resource download(UUID id) {

        log.info("Downloading document. Id: {}", id);

        Document document = getDocument(id);

        auditLogService.log(
                AuditModule.DOCUMENT,
                AuditAction.DOWNLOAD,
                document.getId(),
                "Document downloaded: " + document.getFileName()
        );

        return fileStorageService.load(
                document.getStoredFileName()
        );
    }

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    public void delete(UUID id) {

        log.info("Deleting document. Id: {}", id);

        Document document = getDocument(id);

        auditLogService.log(
                AuditModule.DOCUMENT,
                AuditAction.DELETE,
                document.getId(),
                "Document deleted: " + document.getFileName()
        );

        fileStorageService.delete(
                document.getStoredFileName()
        );

        documentRepository.delete(document);

        log.info(
                "Document deleted successfully. Id: {}",
                id
        );
    }

    private Employee getEmployee(UUID employeeId) {

        UUID organizationId = tenantService.getOrganizationId();

        return employeeRepository
                .findByIdAndOrganizationId(
                        employeeId,
                        organizationId
                )
                .orElseThrow(() -> {

                    log.warn(
                            "Employee not found. Id: {}, Organization: {}",
                            employeeId,
                            organizationId
                    );

                    return new ResourceNotFoundException(
                            "Employee not found."
                    );
                });
    }

    private Document getDocument(UUID id) {

        UUID organizationId = tenantService.getOrganizationId();

        return documentRepository
                .findByIdAndOrganizationId(
                        id,
                        organizationId
                )
                .orElseThrow(() -> {

                    log.warn(
                            "Document not found. Id: {}, Organization: {}",
                            id,
                            organizationId
                    );

                    return new ResourceNotFoundException(
                            "Document not found."
                    );
                });
    }

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','MANAGER')")
    public Page<DocumentResponse> findAllByEmployee(
            UUID employeeId,
            Pageable pageable
    ) {

        log.info(
                "Fetching documents for employee: {}",
                employeeId
        );

        getEmployee(employeeId);

        return documentRepository
                .findAllByEmployeeIdAndOrganizationId(
                        employeeId,
                        tenantService.getOrganizationId(),
                        pageable
                )
                .map(DocumentMapper::toResponse);
    }

}