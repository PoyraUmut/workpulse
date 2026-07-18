package com.workpulse.department.service.impl;

import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.common.security.TenantContext;
import com.workpulse.common.security.TenantService;
import com.workpulse.department.dto.request.CreateDepartmentRequest;
import com.workpulse.department.dto.request.UpdateDepartmentRequest;
import com.workpulse.department.dto.response.DepartmentResponse;
import com.workpulse.department.entity.Department;
import com.workpulse.department.mapper.DepartmentMapper;
import com.workpulse.department.repository.DepartmentRepository;
import com.workpulse.department.service.DepartmentService;
import com.workpulse.organization.entity.Organization;
import com.workpulse.organization.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class DepartmentServiceImpl implements DepartmentService {

    private final TenantService tenantService;
    private final DepartmentRepository departmentRepository;
    private final OrganizationRepository organizationRepository;

    @Override
    public DepartmentResponse create(CreateDepartmentRequest request) {

        log.info("Creating department: {}", request.name());

        UUID organizationId =
                tenantService.getOrganizationId();

        Organization organization =
                tenantService.getCurrentOrganization();

        if (departmentRepository.existsByNameAndOrganizationId(
                request.name(),
                organizationId
        )) {

            log.warn("Department already exists. Name: {}", request.name());

            throw new BusinessException("Department already exists in this organization.");
        }

        Department department = DepartmentMapper.toEntity(request, organization);

        Department savedDepartment = departmentRepository.save(department);

        log.info("Department created successfully. Id: {}", savedDepartment.getId());

        return DepartmentMapper.toResponse(savedDepartment);
    }

    @Override
    public Page<DepartmentResponse> findAll(Pageable pageable) {

        log.info(
                "Fetching departments. Page: {}, Size: {}",
                pageable.getPageNumber(),
                pageable.getPageSize()
        );

        UUID organizationId =
                TenantContext.getCurrentUser().organizationId();

        return departmentRepository
                .findAllByOrganizationId(organizationId, pageable)
                .map(DepartmentMapper::toResponse);
    }

    @Override
    public DepartmentResponse findById(UUID id) {

        log.info("Fetching department. Id: {}", id);

        Department department = getDepartmentById(id);

        return DepartmentMapper.toResponse(department);
    }

    @Override
    public DepartmentResponse update(UUID id, UpdateDepartmentRequest request) {

        log.info("Updating department. Id: {}", id);

        Department department = getDepartmentById(id);

        if (departmentRepository.existsByNameAndOrganizationIdAndIdNot(
                request.name(),
                department.getOrganization().getId(),
                id
        )) {

            log.warn("Department update failed. Name already exists: {}", request.name());

            throw new BusinessException("Department already exists in this organization.");
        }

        department.setName(request.name());
        department.setDescription(request.description());

        Department updatedDepartment = departmentRepository.save(department);

        log.info("Department updated successfully. Id: {}", id);

        return DepartmentMapper.toResponse(updatedDepartment);
    }

    @Override
    public void delete(UUID id) {

        log.info("Deleting department. Id: {}", id);

        Department department = getDepartmentById(id);

        departmentRepository.delete(department);

        log.info("Department deleted successfully. Id: {}", id);
    }

    private Department getDepartmentById(UUID id) {

        UUID organizationId =
                TenantContext.getCurrentUser().organizationId();

        return departmentRepository
                .findByIdAndOrganizationId(id, organizationId)
                .orElseThrow(() -> {

                    log.warn(
                            "Department not found. Id: {}, Organization: {}",
                            id,
                            organizationId
                    );

                    return new ResourceNotFoundException("Department not found.");
                });
    }

}