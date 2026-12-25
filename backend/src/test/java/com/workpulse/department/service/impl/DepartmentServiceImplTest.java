package com.workpulse.department.service.impl;

import com.workpulse.audit.enums.AuditAction;
import com.workpulse.audit.enums.AuditModule;
import com.workpulse.audit.service.AuditLogService;
import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.common.security.TenantService;
import com.workpulse.department.dto.request.CreateDepartmentRequest;
import com.workpulse.department.dto.request.UpdateDepartmentRequest;
import com.workpulse.department.dto.response.DepartmentResponse;
import com.workpulse.department.entity.Department;
import com.workpulse.department.enums.DepartmentStatus;
import com.workpulse.department.repository.DepartmentRepository;
import com.workpulse.organization.entity.Organization;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DepartmentServiceImplTest {

    @Mock
    private TenantService tenantService;

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private DepartmentServiceImpl departmentService;

    @Test
    void create_shouldSaveDepartmentLogAuditEntryAndReturnResponse_whenNameIsAvailable() {

        // Arrange
        UUID organizationId = UUID.randomUUID();
        UUID departmentId = UUID.randomUUID();
        CreateDepartmentRequest request = createRequest();
        Organization organization = organization(organizationId);
        Department savedDepartment = departmentForResponse(departmentId, organization, request.name(), request.description());
        ArgumentCaptor<Department> departmentCaptor = ArgumentCaptor.forClass(Department.class);
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(tenantService.getCurrentOrganization()).thenReturn(organization);
        when(departmentRepository.existsByNameAndOrganizationId(request.name(), organizationId)).thenReturn(false);
        when(departmentRepository.save(any(Department.class))).thenReturn(savedDepartment);

        // Act
        DepartmentResponse response = departmentService.create(request);

        // Assert
        verify(tenantService).getOrganizationId();
        verify(tenantService).getCurrentOrganization();
        verify(departmentRepository).existsByNameAndOrganizationId(request.name(), organizationId);
        verify(departmentRepository).save(departmentCaptor.capture());
        Department capturedDepartment = departmentCaptor.getValue();
        verify(auditLogService).log(
                AuditModule.DEPARTMENT,
                AuditAction.CREATE,
                departmentId,
                "Department created: " + request.name()
        );
        verifyNoMoreInteractions(tenantService, departmentRepository, auditLogService);

        assertEquals(request.name(), capturedDepartment.getName());
        assertEquals(request.description(), capturedDepartment.getDescription());
        assertEquals(DepartmentStatus.ACTIVE, capturedDepartment.getStatus());
        assertEquals(organization, capturedDepartment.getOrganization());
        assertEquals(departmentId, response.id());
        assertEquals(request.name(), response.name());
        assertEquals(request.description(), response.description());
        assertEquals(organizationId, response.organizationId());
    }

    @Test
    void create_shouldThrowBusinessException_whenDepartmentNameAlreadyExists() {

        // Arrange
        UUID organizationId = UUID.randomUUID();
        CreateDepartmentRequest request = createRequest();
        Organization organization = new Organization();
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(tenantService.getCurrentOrganization()).thenReturn(organization);
        when(departmentRepository.existsByNameAndOrganizationId(request.name(), organizationId)).thenReturn(true);

        // Act
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> departmentService.create(request)
        );

        // Assert
        assertEquals("Department already exists in this organization.", exception.getMessage());
        verify(tenantService).getOrganizationId();
        verify(tenantService).getCurrentOrganization();
        verify(departmentRepository).existsByNameAndOrganizationId(request.name(), organizationId);
        verifyNoMoreInteractions(tenantService, departmentRepository);
        verifyNoInteractions(auditLogService);
    }

    @Test
    void findAll_shouldReturnMappedDepartmentsForCurrentOrganization() {

        // Arrange
        UUID organizationId = UUID.randomUUID();
        Pageable pageable = PageRequest.of(0, 10);
        Organization organization = organization(organizationId);
        Department department = departmentForResponse(
                UUID.randomUUID(),
                organization,
                "Engineering",
                "Builds the product"
        );
        Page<Department> departmentPage = new PageImpl<>(List.of(department), pageable, 1);
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(departmentRepository.findAllByOrganizationId(organizationId, pageable)).thenReturn(departmentPage);

        // Act
        Page<DepartmentResponse> responsePage = departmentService.findAll(pageable);

        // Assert
        assertEquals(1, responsePage.getTotalElements());
        assertEquals(department.getId(), responsePage.getContent().getFirst().id());
        assertEquals(department.getName(), responsePage.getContent().getFirst().name());
        verify(tenantService).getOrganizationId();
        verify(departmentRepository).findAllByOrganizationId(organizationId, pageable);
        verifyNoMoreInteractions(tenantService, departmentRepository);
        verifyNoInteractions(auditLogService);
    }

    @Test
    void findById_shouldReturnMappedDepartment_whenDepartmentExistsForCurrentOrganization() {

        // Arrange
        UUID organizationId = UUID.randomUUID();
        UUID departmentId = UUID.randomUUID();
        Organization organization = organization(organizationId);
        Department department = departmentForResponse(departmentId, organization, "Engineering", "Builds the product");
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(departmentRepository.findByIdAndOrganizationId(departmentId, organizationId))
                .thenReturn(Optional.of(department));

        // Act
        DepartmentResponse response = departmentService.findById(departmentId);

        // Assert
        assertEquals(departmentId, response.id());
        assertEquals("Engineering", response.name());
        assertEquals(organizationId, response.organizationId());
        verify(tenantService).getOrganizationId();
        verify(departmentRepository).findByIdAndOrganizationId(departmentId, organizationId);
        verifyNoMoreInteractions(tenantService, departmentRepository);
        verifyNoInteractions(auditLogService);
    }

    @Test
    void findById_shouldThrowResourceNotFoundException_whenDepartmentDoesNotExistForCurrentOrganization() {

        // Arrange
        UUID organizationId = UUID.randomUUID();
        UUID departmentId = UUID.randomUUID();
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(departmentRepository.findByIdAndOrganizationId(departmentId, organizationId))
                .thenReturn(Optional.empty());

        // Act
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> departmentService.findById(departmentId)
        );

        // Assert
        assertEquals("Department not found.", exception.getMessage());
        verify(tenantService).getOrganizationId();
        verify(departmentRepository).findByIdAndOrganizationId(departmentId, organizationId);
        verifyNoMoreInteractions(tenantService, departmentRepository);
        verifyNoInteractions(auditLogService);
    }

    @Test
    void update_shouldUpdateSaveLogAuditEntryAndReturnResponse_whenNameIsAvailable() {

        // Arrange
        UUID organizationId = UUID.randomUUID();
        UUID departmentId = UUID.randomUUID();
        UpdateDepartmentRequest request = updateRequest();
        Organization organization = organization(organizationId);
        Department department = departmentForUpdate(organization);
        Department updatedDepartment = departmentForResponse(
                departmentId,
                organization,
                request.name(),
                request.description()
        );
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(departmentRepository.findByIdAndOrganizationId(departmentId, organizationId))
                .thenReturn(Optional.of(department));
        when(departmentRepository.existsByNameAndOrganizationIdAndIdNot(request.name(), organizationId, departmentId))
                .thenReturn(false);
        when(departmentRepository.save(department)).thenReturn(updatedDepartment);

        // Act
        DepartmentResponse response = departmentService.update(departmentId, request);

        // Assert
        verify(tenantService).getOrganizationId();
        verify(departmentRepository).findByIdAndOrganizationId(departmentId, organizationId);
        verify(departmentRepository).existsByNameAndOrganizationIdAndIdNot(request.name(), organizationId, departmentId);
        verify(department).getOrganization();
        verify(department).setName(request.name());
        verify(department).setDescription(request.description());
        verify(departmentRepository).save(department);
        verify(auditLogService).log(
                AuditModule.DEPARTMENT,
                AuditAction.UPDATE,
                departmentId,
                "Department updated: " + request.name()
        );
        verifyNoMoreInteractions(tenantService, departmentRepository, department, auditLogService);

        assertEquals(departmentId, response.id());
        assertEquals(request.name(), response.name());
        assertEquals(request.description(), response.description());
    }

    @Test
    void update_shouldThrowBusinessException_whenAnotherDepartmentUsesName() {

        // Arrange
        UUID organizationId = UUID.randomUUID();
        UUID departmentId = UUID.randomUUID();
        UpdateDepartmentRequest request = updateRequest();
        Organization organization = organization(organizationId);
        Department department = departmentForUpdate(organization);
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(departmentRepository.findByIdAndOrganizationId(departmentId, organizationId))
                .thenReturn(Optional.of(department));
        when(departmentRepository.existsByNameAndOrganizationIdAndIdNot(request.name(), organizationId, departmentId))
                .thenReturn(true);

        // Act
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> departmentService.update(departmentId, request)
        );

        // Assert
        assertEquals("Department already exists in this organization.", exception.getMessage());
        verify(tenantService).getOrganizationId();
        verify(departmentRepository).findByIdAndOrganizationId(departmentId, organizationId);
        verify(departmentRepository).existsByNameAndOrganizationIdAndIdNot(request.name(), organizationId, departmentId);
        verify(department).getOrganization();
        verify(department, never()).setName(any());
        verify(department, never()).setDescription(any());
        verify(departmentRepository, never()).save(any(Department.class));
        verifyNoMoreInteractions(tenantService, departmentRepository, department);
        verifyNoInteractions(auditLogService);
    }

    @Test
    void update_shouldThrowResourceNotFoundException_whenDepartmentDoesNotExistForCurrentOrganization() {

        // Arrange
        UUID organizationId = UUID.randomUUID();
        UUID departmentId = UUID.randomUUID();
        UpdateDepartmentRequest request = updateRequest();
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(departmentRepository.findByIdAndOrganizationId(departmentId, organizationId))
                .thenReturn(Optional.empty());

        // Act
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> departmentService.update(departmentId, request)
        );

        // Assert
        assertEquals("Department not found.", exception.getMessage());
        verify(tenantService).getOrganizationId();
        verify(departmentRepository).findByIdAndOrganizationId(departmentId, organizationId);
        verifyNoMoreInteractions(tenantService, departmentRepository);
        verifyNoInteractions(auditLogService);
    }

    @Test
    void delete_shouldDeactivateDepartmentAndLogAuditEntry_whenDepartmentExistsForCurrentOrganization() {

        UUID organizationId = UUID.randomUUID();
        UUID departmentId = UUID.randomUUID();
        Department department = departmentForDelete(departmentId, "Engineering");
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(departmentRepository.findByIdAndOrganizationId(departmentId, organizationId))
                .thenReturn(Optional.of(department));

        departmentService.delete(departmentId);

        verify(tenantService).getOrganizationId();
        verify(departmentRepository).findByIdAndOrganizationId(departmentId, organizationId);
        verify(department).setStatus(DepartmentStatus.PASSIVE);
        verify(departmentRepository).save(department);
        verify(auditLogService).log(
                AuditModule.DEPARTMENT,
                AuditAction.UPDATE,
                departmentId,
                "Department deactivated: Engineering"
        );
        verifyNoMoreInteractions(tenantService, departmentRepository, department, auditLogService);
    }

    @Test
    void delete_shouldThrowResourceNotFoundException_whenDepartmentDoesNotExistForCurrentOrganization() {

        // Arrange
        UUID organizationId = UUID.randomUUID();
        UUID departmentId = UUID.randomUUID();
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(departmentRepository.findByIdAndOrganizationId(departmentId, organizationId))
                .thenReturn(Optional.empty());

        // Act
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> departmentService.delete(departmentId)
        );

        // Assert
        assertEquals("Department not found.", exception.getMessage());
        verify(tenantService).getOrganizationId();
        verify(departmentRepository).findByIdAndOrganizationId(departmentId, organizationId);
        verifyNoMoreInteractions(tenantService, departmentRepository);
        verifyNoInteractions(auditLogService);
    }

    private CreateDepartmentRequest createRequest() {
        return new CreateDepartmentRequest("Engineering", "Builds the product");
    }

    private UpdateDepartmentRequest updateRequest() {
        return new UpdateDepartmentRequest("Product Engineering", "Builds and improves the product");
    }

    private Organization organization(UUID organizationId) {
        Organization organization = mock(Organization.class);
        when(organization.getId()).thenReturn(organizationId);
        return organization;
    }

    private Department departmentForResponse(
            UUID departmentId,
            Organization organization,
            String name,
            String description
    ) {
        Department department = mock(Department.class);
        when(department.getId()).thenReturn(departmentId);
        when(department.getOrganization()).thenReturn(organization);
        when(department.getName()).thenReturn(name);
        when(department.getDescription()).thenReturn(description);
        return department;
    }

    private Department departmentForUpdate(Organization organization) {
        Department department = mock(Department.class);
        when(department.getOrganization()).thenReturn(organization);
        return department;
    }

    private Department departmentForDelete(UUID departmentId, String name) {
        Department department = mock(Department.class);
        when(department.getId()).thenReturn(departmentId);
        when(department.getName()).thenReturn(name);
        return department;
    }
}
