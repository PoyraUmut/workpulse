package com.workpulse.branch.service.impl;

import com.workpulse.audit.enums.AuditAction;
import com.workpulse.audit.enums.AuditModule;
import com.workpulse.audit.service.AuditLogService;
import com.workpulse.branch.dto.request.CreateBranchRequest;
import com.workpulse.branch.dto.request.UpdateBranchRequest;
import com.workpulse.branch.dto.response.BranchResponse;
import com.workpulse.branch.entity.Branch;
import com.workpulse.branch.enums.BranchStatus;
import com.workpulse.branch.repository.BranchRepository;
import com.workpulse.branch.service.BranchService;
import com.workpulse.employee.enums.EmployeeStatus;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.common.security.TenantService;
import com.workpulse.organization.entity.Organization;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BranchServiceImpl implements BranchService {

    private final TenantService tenantService;
    private final BranchRepository branchRepository;
    private final EmployeeRepository employeeRepository;
    private final AuditLogService auditLogService;

    @Override
    @Transactional
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public BranchResponse create(CreateBranchRequest request) {
        UUID organizationId = tenantService.getOrganizationId();
        String name = request.name().trim();
        if (branchRepository.existsByNameAndOrganizationId(name, organizationId)) {
            throw new BusinessException("Branch already exists in this organization.");
        }

        Organization organization = tenantService.getCurrentOrganization();
        Branch branch = new Branch();
        branch.setName(name);
        branch.setAddress(request.address());
        branch.setPhone(request.phone());
        branch.setStatus(BranchStatus.ACTIVE);
        branch.setOrganization(organization);

        Branch saved = branchRepository.save(branch);
        auditLogService.log(AuditModule.ORGANIZATION, AuditAction.CREATE, saved.getId(),
                "Branch created: " + saved.getName());
        return toResponse(saved);
    }

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public Page<BranchResponse> findAll(Pageable pageable) {
        return branchRepository.findAllByOrganizationId(tenantService.getOrganizationId(), pageable)
                .map(this::toResponse);
    }

    @Override
    @Transactional
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public BranchResponse update(UUID id, UpdateBranchRequest request) {
        Branch branch = getBranch(id);
        UUID organizationId = tenantService.getOrganizationId();
        String name = request.name().trim();
        if (branchRepository.existsByNameAndOrganizationIdAndIdNot(name, organizationId, id)) {
            throw new BusinessException("Branch already exists in this organization.");
        }

        branch.setName(name);
        branch.setAddress(request.address());
        branch.setPhone(request.phone());
        Branch saved = branchRepository.save(branch);
        auditLogService.log(AuditModule.ORGANIZATION, AuditAction.UPDATE, saved.getId(),
                "Branch updated: " + saved.getName());
        return toResponse(saved);
    }

    @Override
    @Transactional
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public void deactivate(UUID id) {
        Branch branch = getBranch(id);
        if (branch.getStatus() == BranchStatus.PASSIVE) {
            return;
        }
        if (branchRepository.countByOrganizationIdAndStatus(
                tenantService.getOrganizationId(), BranchStatus.ACTIVE) <= 1) {
            throw new BusinessException("The organization must have at least one active branch.");
        }
        if (employeeRepository.countByBranch_IdAndStatusIn(id, java.util.List.of(EmployeeStatus.ACTIVE, EmployeeStatus.ON_LEAVE)) > 0) {
            throw new BusinessException("Reassign active employees before deactivating this branch.");
        }
        branch.setStatus(BranchStatus.PASSIVE);
        branchRepository.save(branch);
        auditLogService.log(AuditModule.ORGANIZATION, AuditAction.UPDATE, branch.getId(),
                "Branch deactivated: " + branch.getName());
    }


    @Override
    @Transactional
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public BranchResponse activate(UUID id) {
        Branch branch = getBranch(id);
        if (branch.getStatus() == BranchStatus.ACTIVE) return toResponse(branch);
        branch.setStatus(BranchStatus.ACTIVE);
        Branch saved = branchRepository.save(branch);
        auditLogService.log(AuditModule.ORGANIZATION, AuditAction.UPDATE, saved.getId(), "Branch activated: " + saved.getName());
        return toResponse(saved);
    }

    private Branch getBranch(UUID id) {
        return branchRepository.findByIdAndOrganizationId(id, tenantService.getOrganizationId())
                .orElseThrow(() -> new ResourceNotFoundException("Branch not found."));
    }

    private BranchResponse toResponse(Branch branch) {
        return new BranchResponse(branch.getId(), branch.getName(), branch.getAddress(), branch.getPhone(),
                branch.getStatus(), branch.getOrganization().getId(), branch.getCreatedAt(), branch.getUpdatedAt());
    }
}
