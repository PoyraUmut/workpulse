package com.workpulse.document.service.impl;

import com.workpulse.audit.enums.AuditAction;
import com.workpulse.audit.enums.AuditModule;
import com.workpulse.audit.service.AuditLogService;
import com.workpulse.auth.entity.User;
import com.workpulse.auth.enums.UserRole;
import com.workpulse.auth.repository.UserRepository;
import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.common.security.TenantService;
import com.workpulse.document.dto.request.UploadDocumentRequest;
import com.workpulse.document.dto.response.DocumentResponse;
import com.workpulse.document.entity.Document;
import com.workpulse.document.enums.DocumentCategory;
import com.workpulse.document.mapper.DocumentMapper;
import com.workpulse.document.repository.DocumentRepository;
import com.workpulse.document.service.DocumentService;
import com.workpulse.document.storage.DocumentFileValidator;
import com.workpulse.document.storage.FileStorageService;
import com.workpulse.employee.entity.Employee;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.organization.entity.Organization;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentServiceImpl implements DocumentService {

    private static final List<DocumentCategory> MANAGER_RESTRICTED_CATEGORIES =
            List.of(DocumentCategory.CONTRACT, DocumentCategory.IDENTITY);

    private final DocumentRepository documentRepository;
    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final TenantService tenantService;
    private final FileStorageService fileStorageService;
    private final AuditLogService auditLogService;

    @Override
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','EMPLOYEE')")
    public DocumentResponse upload(
            MultipartFile file,
            UploadDocumentRequest request
    ) {

        Employee employee;
        if (tenantService.getRole() == UserRole.EMPLOYEE) {
            employee = getCurrentEmployee();
            if (request.employeeId() != null && !request.employeeId().equals(employee.getId())) {
                throw new AccessDeniedException("Employees can only upload their own documents.");
            }
        } else {
            if (request.employeeId() == null) {
                throw new BusinessException("An employee must be selected for this document.");
            }
            employee = getAccessibleEmployee(request.employeeId());
        }
        assertCanAccessCategory(request.category(), employee);
        Organization organization = tenantService.getCurrentOrganization();
        String contentType = DocumentFileValidator.detectContentType(file);
        String storedFileName = fileStorageService.store(file);

        Document document = new Document();
        document.setFileName(file.getOriginalFilename());
        document.setStoredFileName(storedFileName);
        document.setFileType(contentType);
        document.setFileSize(file.getSize());
        document.setStoragePath("uploads/documents/" + storedFileName);
        document.setCategory(request.category());
        document.setEmployee(employee);
        document.setOrganization(organization);

        Document savedDocument;
        try {
            savedDocument = documentRepository.save(document);
        } catch (RuntimeException exception) {
            try {
                fileStorageService.delete(storedFileName);
            } catch (RuntimeException cleanupException) {
                exception.addSuppressed(cleanupException);
                log.error("Failed to clean up stored document after database persistence failed: {}", storedFileName);
            }
            throw exception;
        }

        auditLogService.log(
                AuditModule.DOCUMENT,
                AuditAction.UPLOAD,
                savedDocument.getId(),
                "Document uploaded: " + savedDocument.getFileName()
        );

        return DocumentMapper.toResponse(savedDocument);
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','EMPLOYEE')")
    public Page<DocumentResponse> findAll(Pageable pageable) {

        UUID organizationId = tenantService.getOrganizationId();

        return switch (tenantService.getRole()) {
            case ADMIN -> documentRepository
                    .findAllByOrganizationId(organizationId, pageable)
                    .map(DocumentMapper::toResponse);
            case MANAGER -> documentRepository
                    .findAllForManager(
                            getCurrentEmployee().getId(),
                            organizationId,
                            MANAGER_RESTRICTED_CATEGORIES,
                            pageable
                    )
                    .map(DocumentMapper::toResponse);
            case EMPLOYEE -> documentRepository
                    .findAllByEmployeeIdAndOrganizationId(
                            getCurrentEmployee().getId(),
                            organizationId,
                            pageable
                    )
                    .map(DocumentMapper::toResponse);
            default -> throw new AccessDeniedException("Document access is not permitted.");
        };
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','EMPLOYEE')")
    public DocumentResponse findById(UUID id) {
        Document document = getDocument(id);
        assertCanAccess(document.getEmployee());
        assertCanAccessCategory(document.getCategory(), document.getEmployee());
        return DocumentMapper.toResponse(document);
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','EMPLOYEE')")
    public Resource download(UUID id) {

        Document document = getDocument(id);
        assertCanAccess(document.getEmployee());
        assertCanAccessCategory(document.getCategory(), document.getEmployee());

        auditLogService.log(
                AuditModule.DOCUMENT,
                AuditAction.DOWNLOAD,
                document.getId(),
                "Document downloaded: " + document.getFileName()
        );

        return fileStorageService.load(document.getStoredFileName());
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(UUID id) {

        Document document = getDocument(id);

        auditLogService.log(
                AuditModule.DOCUMENT,
                AuditAction.DELETE,
                document.getId(),
                "Document deleted: " + document.getFileName()
        );

        fileStorageService.delete(document.getStoredFileName());
        documentRepository.delete(document);
    }

    private Employee getAccessibleEmployee(UUID employeeId) {

        Employee employee = employeeRepository
                .findByIdAndOrganizationId(employeeId, tenantService.getOrganizationId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found."));

        assertCanAccess(employee);
        return employee;
    }

    private Employee getCurrentEmployee() {

        User user = userRepository
                .findByIdAndOrganization_Id(
                        tenantService.getUserId(),
                        tenantService.getOrganizationId()
                )
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        if (user.getEmployee() == null) {
            throw new ResourceNotFoundException("Employee profile not found.");
        }

        return user.getEmployee();
    }

    private void assertCanAccess(Employee employee) {

        UserRole role = tenantService.getRole();

        if (role == UserRole.ADMIN) {
            return;
        }

        Employee currentEmployee = getCurrentEmployee();

        if (role == UserRole.EMPLOYEE && employee.getId().equals(currentEmployee.getId())) {
            return;
        }

        if (role == UserRole.MANAGER
                && (employee.getId().equals(currentEmployee.getId())
                || (employee.getManager() != null
                && employee.getManager().getId().equals(currentEmployee.getId())))) {
            return;
        }

        throw new AccessDeniedException("You are not allowed to access this employee's documents.");
    }

    private void assertCanAccessCategory(DocumentCategory category, Employee employee) {

        if (tenantService.getRole() == UserRole.MANAGER
                && !employee.getId().equals(getCurrentEmployee().getId())
                && !category.isManagerVisible()) {
            throw new AccessDeniedException("You are not allowed to access this document category.");
        }
    }

    private Document getDocument(UUID id) {

        return documentRepository
                .findByIdAndOrganizationId(id, tenantService.getOrganizationId())
                .orElseThrow(() -> new ResourceNotFoundException("Document not found."));
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','EMPLOYEE')")
    public Page<DocumentResponse> findAllByEmployee(
            UUID employeeId,
            Pageable pageable
    ) {

        Employee employee = getAccessibleEmployee(employeeId);

        if (tenantService.getRole() == UserRole.MANAGER) {
            Employee currentEmployee = getCurrentEmployee();
            if (employee.getId().equals(currentEmployee.getId())) {
                return documentRepository
                        .findAllByEmployeeIdAndOrganizationId(
                                employee.getId(),
                                tenantService.getOrganizationId(),
                                pageable
                        )
                        .map(DocumentMapper::toResponse);
            }
            return documentRepository
                    .findAllByEmployeeIdAndEmployee_Manager_IdAndOrganization_IdAndCategoryNotIn(
                            employee.getId(),
                            currentEmployee.getId(),
                            tenantService.getOrganizationId(),
                            MANAGER_RESTRICTED_CATEGORIES,
                            pageable
                    )
                    .map(DocumentMapper::toResponse);
        }

        return documentRepository
                .findAllByEmployeeIdAndOrganizationId(
                        employee.getId(),
                        tenantService.getOrganizationId(),
                        pageable
                )
                .map(DocumentMapper::toResponse);
    }

}