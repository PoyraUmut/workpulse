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
import com.workpulse.department.mapper.DepartmentMapper;
import com.workpulse.department.repository.DepartmentRepository;
import com.workpulse.department.service.DepartmentService;
import com.workpulse.organization.entity.Organization;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class DepartmentServiceImpl implements DepartmentService {

    private final TenantService tenantService;
    private final DepartmentRepository departmentRepository;
    private final AuditLogService auditLogService;

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public DepartmentResponse create(CreateDepartmentRequest request) {

        log.info("Creating department: {}", request.name());

        UUID organizationId = tenantService.getOrganizationId();

        Organization organization = tenantService.getCurrentOrganization();

        if (departmentRepository.existsByNameAndOrganizationId(
                request.name(),
                organizationId
        )) {

            log.warn("Department already exists. Name: {}", request.name());

            throw new BusinessException(
                    "Department already exists in this organization."
            );
        }

        Department department =
                DepartmentMapper.toEntity(request, organization);

        Department savedDepartment =
                departmentRepository.save(department);

        auditLogService.log(
                AuditModule.DEPARTMENT,
                AuditAction.CREATE,
                savedDepartment.getId(),
                "Department created: " + savedDepartment.getName()
        );

        log.info(
                "Department created successfully. Id: {}",
                savedDepartment.getId()
        );

        return DepartmentMapper.toResponse(savedDepartment);
    }

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public Page<DepartmentResponse> findAll(Pageable pageable) {

        log.info(
                "Fetching departments. Page: {}, Size: {}",
                pageable.getPageNumber(),
                pageable.getPageSize()
        );

        return departmentRepository
                .findAllByOrganizationId(
                        tenantService.getOrganizationId(),
                        pageable
                )
                .map(DepartmentMapper::toResponse);
    }

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public DepartmentResponse findById(UUID id) {

        log.info("Fetching department. Id: {}", id);

        Department department = getDepartmentById(id);

        return DepartmentMapper.toResponse(department);
    }

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public DepartmentResponse update(UUID id, UpdateDepartmentRequest request) {

        log.info("Updating department. Id: {}", id);

        Department department = getDepartmentById(id);

        if (departmentRepository.existsByNameAndOrganizationIdAndIdNot(
                request.name(),
                department.getOrganization().getId(),
                id
        )) {

            log.warn(
                    "Department update failed. Name already exists: {}",
                    request.name()
            );

            throw new BusinessException(
                    "Department already exists in this organization."
            );
        }

        department.setName(request.name());
        department.setDescription(request.description());

        Department updatedDepartment =
                departmentRepository.save(department);

        auditLogService.log(
                AuditModule.DEPARTMENT,
                AuditAction.UPDATE,
                updatedDepartment.getId(),
                "Department updated: " + updatedDepartment.getName()
        );

        log.info("Department updated successfully. Id: {}", id);

        return DepartmentMapper.toResponse(updatedDepartment);
    }

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public void delete(UUID id) {

        log.info("Deleting department. Id: {}", id);

        Department department = getDepartmentById(id);

        department.setStatus(DepartmentStatus.PASSIVE);
        departmentRepository.save(department);

        auditLogService.log(
                AuditModule.DEPARTMENT,
                AuditAction.UPDATE,
                department.getId(),
                "Department deactivated: " + department.getName()
        );

        log.info("Department deleted successfully. Id: {}", id);
    }

    private Department getDepartmentById(UUID id) {

        UUID organizationId = tenantService.getOrganizationId();

        return departmentRepository
                .findByIdAndOrganizationId(id, organizationId)
                .orElseThrow(() -> {

                    log.warn(
                            "Department not found. Id: {}, Organization: {}",
                            id,
                            organizationId
                    );

                    return new ResourceNotFoundException(
                            "Department not found."
                    );
                });
    }

}