package com.workpulse.document.service.impl;

import com.workpulse.auth.entity.User;
import com.workpulse.auth.enums.UserRole;
import com.workpulse.auth.repository.UserRepository;
import com.workpulse.audit.service.AuditLogService;
import com.workpulse.common.security.TenantService;
import com.workpulse.document.dto.request.UploadDocumentRequest;
import com.workpulse.document.enums.DocumentCategory;
import com.workpulse.document.repository.DocumentRepository;
import com.workpulse.organization.entity.Organization;
import com.workpulse.document.storage.FileStorageService;
import com.workpulse.employee.entity.Employee;
import com.workpulse.employee.repository.EmployeeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import com.workpulse.common.exception.ResourceNotFoundException;
import org.springframework.web.multipart.MultipartFile;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocumentServiceImplTest {

    @Mock
    private DocumentRepository documentRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private TenantService tenantService;

    @Mock
    private FileStorageService fileStorageService;

    @Mock
    private AuditLogService auditLogService;

    @Mock
    private MultipartFile file;

    private DocumentServiceImpl documentService;

    private final UUID organizationId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        documentService = new DocumentServiceImpl(
                documentRepository,
                employeeRepository,
                userRepository,
                tenantService,
                fileStorageService,
                auditLogService
        );

        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        lenient().when(tenantService.getUserId()).thenReturn(userId);
    }

    @Test
    void download_shouldNotExposeDocumentFromAnotherOrganization() {
        UUID documentId = UUID.randomUUID();
        when(documentRepository.findByIdAndOrganizationId(documentId, organizationId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> documentService.download(documentId)
        );

        verify(documentRepository).findByIdAndOrganizationId(documentId, organizationId);
        verifyNoInteractions(fileStorageService);
    }

    @Test
    void upload_shouldRejectEmployee_whenTargetIsAnotherEmployee() {
        UUID targetEmployeeId = UUID.randomUUID();
        Employee currentEmployee = employee(UUID.randomUUID());
        User currentUser = new User();
        currentUser.setEmployee(currentEmployee);

        when(tenantService.getRole()).thenReturn(UserRole.EMPLOYEE);
        when(userRepository.findByIdAndOrganization_Id(userId, organizationId))
                .thenReturn(Optional.of(currentUser));
        UploadDocumentRequest request = new UploadDocumentRequest(
                targetEmployeeId,
                DocumentCategory.OTHER
        );

        assertThrows(
                AccessDeniedException.class,
                () -> documentService.upload(file, request)
        );

        verifyNoInteractions(fileStorageService, documentRepository);
    }

    @Test
    void upload_shouldRejectManager_whenTargetIsNotDirectReport() {
        UUID targetEmployeeId = UUID.randomUUID();
        Employee currentEmployee = employee(UUID.randomUUID());
        Employee anotherManager = employee(UUID.randomUUID());
        Employee targetEmployee = mock(Employee.class);
        when(targetEmployee.getId()).thenReturn(targetEmployeeId);
        when(targetEmployee.getManager()).thenReturn(anotherManager);

        User currentUser = new User();
        currentUser.setEmployee(currentEmployee);

        when(tenantService.getRole()).thenReturn(UserRole.MANAGER);
        when(userRepository.findByIdAndOrganization_Id(userId, organizationId))
                .thenReturn(Optional.of(currentUser));
        when(employeeRepository.findByIdAndOrganizationId(targetEmployeeId, organizationId))
                .thenReturn(Optional.of(targetEmployee));

        UploadDocumentRequest request = new UploadDocumentRequest(
                targetEmployeeId,
                DocumentCategory.OTHER
        );

        assertThrows(
                AccessDeniedException.class,
                () -> documentService.upload(file, request)
        );

        verifyNoInteractions(fileStorageService, documentRepository);
    }

    @Test
    void upload_shouldRejectManager_whenCategoryIsRestricted() {
        UUID targetEmployeeId = UUID.randomUUID();
        Employee currentEmployee = employee(UUID.randomUUID());
        Employee targetEmployee = mock(Employee.class);
        when(targetEmployee.getId()).thenReturn(targetEmployeeId);
        when(targetEmployee.getManager()).thenReturn(currentEmployee);

        User currentUser = new User();
        currentUser.setEmployee(currentEmployee);

        when(tenantService.getRole()).thenReturn(UserRole.MANAGER);
        when(userRepository.findByIdAndOrganization_Id(userId, organizationId))
                .thenReturn(Optional.of(currentUser));
        when(employeeRepository.findByIdAndOrganizationId(targetEmployeeId, organizationId))
                .thenReturn(Optional.of(targetEmployee));

        UploadDocumentRequest request = new UploadDocumentRequest(
                targetEmployeeId,
                DocumentCategory.IDENTITY
        );

        assertThrows(
                AccessDeniedException.class,
                () -> documentService.upload(file, request)
        );

        verifyNoInteractions(fileStorageService, documentRepository);
    }

    @Test
    void findById_shouldRejectManager_whenDocumentCategoryIsRestricted() {
        UUID documentId = UUID.randomUUID();
        UUID targetEmployeeId = UUID.randomUUID();
        Employee currentEmployee = employee(UUID.randomUUID());
        Employee targetEmployee = mock(Employee.class);
        when(targetEmployee.getId()).thenReturn(targetEmployeeId);
        when(targetEmployee.getManager()).thenReturn(currentEmployee);

        User currentUser = new User();
        currentUser.setEmployee(currentEmployee);

        com.workpulse.document.entity.Document document =
                mock(com.workpulse.document.entity.Document.class);
        when(document.getEmployee()).thenReturn(targetEmployee);
        when(document.getCategory()).thenReturn(DocumentCategory.CONTRACT);

        when(tenantService.getRole()).thenReturn(UserRole.MANAGER);
        when(userRepository.findByIdAndOrganization_Id(userId, organizationId))
                .thenReturn(Optional.of(currentUser));
        when(documentRepository.findByIdAndOrganizationId(documentId, organizationId))
                .thenReturn(Optional.of(document));

        assertThrows(
                AccessDeniedException.class,
                () -> documentService.findById(documentId)
        );
    }


    @Test
    void upload_shouldUseAuthenticatedEmployee_whenEmployeeIdIsOmitted() throws Exception {
        UUID employeeId = UUID.randomUUID();
        Employee currentEmployee = employee(employeeId);
        when(currentEmployee.getFullName()).thenReturn("Test Employee");
        User currentUser = new User();
        currentUser.setEmployee(currentEmployee);

        when(tenantService.getRole()).thenReturn(UserRole.EMPLOYEE);
        when(userRepository.findByIdAndOrganization_Id(userId, organizationId))
                .thenReturn(Optional.of(currentUser));
        when(file.isEmpty()).thenReturn(false);
        when(file.getOriginalFilename()).thenReturn("document.pdf");
        when(file.getBytes()).thenReturn("%PDF-1.7".getBytes());
        when(file.getSize()).thenReturn(8L);
        when(fileStorageService.store(file)).thenReturn("stored-document.pdf");
        when(tenantService.getCurrentOrganization()).thenReturn(mock(Organization.class));
        when(documentRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        documentService.upload(file, new UploadDocumentRequest(null, DocumentCategory.OTHER));

        org.mockito.ArgumentCaptor<com.workpulse.document.entity.Document> captor =
                org.mockito.ArgumentCaptor.forClass(com.workpulse.document.entity.Document.class);
        verify(documentRepository).save(captor.capture());
        org.junit.jupiter.api.Assertions.assertEquals(employeeId, captor.getValue().getEmployee().getId());
    }

    @Test
    void upload_shouldDeleteStoredFile_whenDatabasePersistenceFails() throws Exception {
        Employee currentEmployee = mock(Employee.class);
        User currentUser = new User();
        currentUser.setEmployee(currentEmployee);
        byte[] content = "%PDF-1.7".getBytes();

        when(tenantService.getRole()).thenReturn(UserRole.EMPLOYEE);
        when(userRepository.findByIdAndOrganization_Id(userId, organizationId))
                .thenReturn(Optional.of(currentUser));
        when(file.isEmpty()).thenReturn(false);
        when(file.getOriginalFilename()).thenReturn("document.pdf");
        when(file.getBytes()).thenReturn(content);
        when(file.getSize()).thenReturn((long) content.length);
        when(fileStorageService.store(file)).thenReturn("stored-document.pdf");
        when(tenantService.getCurrentOrganization()).thenReturn(mock(Organization.class));
        when(documentRepository.save(any())).thenThrow(new IllegalStateException("database unavailable"));

        assertThrows(
                IllegalStateException.class,
                () -> documentService.upload(file, new UploadDocumentRequest(null, DocumentCategory.OTHER))
        );

        verify(fileStorageService).delete("stored-document.pdf");
        verifyNoInteractions(auditLogService);
    }


    @Test
    void download_shouldAllowManagerToAccessOwnRestrictedDocument() {
        UUID documentId = UUID.randomUUID();
        UUID employeeId = UUID.randomUUID();
        Employee currentEmployee = employee(employeeId);
        User currentUser = new User();
        currentUser.setEmployee(currentEmployee);

        com.workpulse.document.entity.Document document =
                mock(com.workpulse.document.entity.Document.class);
        when(document.getEmployee()).thenReturn(currentEmployee);
        when(document.getCategory()).thenReturn(DocumentCategory.IDENTITY);
        when(document.getStoredFileName()).thenReturn("manager-identity.pdf");

        when(tenantService.getRole()).thenReturn(UserRole.MANAGER);
        when(userRepository.findByIdAndOrganization_Id(userId, organizationId))
                .thenReturn(Optional.of(currentUser));
        when(documentRepository.findByIdAndOrganizationId(documentId, organizationId))
                .thenReturn(Optional.of(document));
        org.springframework.core.io.Resource resource = mock(org.springframework.core.io.Resource.class);
        when(fileStorageService.load("manager-identity.pdf")).thenReturn(resource);

        org.junit.jupiter.api.Assertions.assertSame(resource, documentService.download(documentId));

        verify(fileStorageService).load("manager-identity.pdf");
        verify(auditLogService).log(any(), any(), any(), any());
    }

    private Employee employee(UUID id) {
        Employee employee = mock(Employee.class);
        when(employee.getId()).thenReturn(id);
        return employee;
    }
}