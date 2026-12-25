package com.workpulse.organization.service.impl;

import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.organization.dto.request.CreateOrganizationRequest;
import com.workpulse.organization.dto.request.UpdateOrganizationRequest;
import com.workpulse.organization.dto.response.OrganizationResponse;
import com.workpulse.organization.entity.Organization;
import com.workpulse.organization.mapper.OrganizationMapper;
import com.workpulse.organization.repository.OrganizationRepository;
import com.workpulse.organization.service.OrganizationService;
import com.workpulse.organizationSettings.service.OrganizationSettingsInitializationService;
import com.workpulse.role.service.RoleInitializationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrganizationServiceImpl implements OrganizationService {

    private final OrganizationRepository organizationRepository;
    private final RoleInitializationService roleInitializationService;
    private final OrganizationSettingsInitializationService organizationSettingsInitializationService;

    @Override
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public OrganizationResponse create(CreateOrganizationRequest request) {

        log.info("Creating organization with email: {}", request.email());

        if (organizationRepository.existsByEmail(request.email())) {

            log.warn("Organization creation failed. Email already exists: {}", request.email());

            throw new BusinessException("Organization email already exists.");
        }

        Organization organization = OrganizationMapper.toEntity(request);

        Organization savedOrganization = organizationRepository.save(organization);

        organizationSettingsInitializationService.initializeDefaultSettings(savedOrganization);

        roleInitializationService.initializeDefaultRoles(savedOrganization);

        log.info("Organization created successfully. Id: {}", savedOrganization.getId());

        return OrganizationMapper.toResponse(savedOrganization);
    }

    @Override
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Page<OrganizationResponse> findAll(Pageable pageable) {

        log.info(
                "Fetching organizations. Page: {}, Size: {}",
                pageable.getPageNumber(),
                pageable.getPageSize()
        );

        return organizationRepository.findAll(pageable)
                .map(OrganizationMapper::toResponse);
    }

    @Override
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public OrganizationResponse findById(UUID id) {

        log.info("Fetching organization. Id: {}", id);

        Organization organization = getOrganizationById(id);

        return OrganizationMapper.toResponse(organization);
    }

    @Override
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public OrganizationResponse update(UUID id, UpdateOrganizationRequest request) {

        log.info("Updating organization. Id: {}", id);

        Organization organization = getOrganizationById(id);

        if (organizationRepository.existsByEmailAndIdNot(request.email(), id)) {

            log.warn("Organization update failed. Email already exists: {}", request.email());

            throw new BusinessException("Organization email already exists.");
        }

        organization.setName(request.name());
        organization.setEmail(request.email());
        organization.setPhone(request.phone());
        organization.setTimezone(request.timezone());
        organization.setCurrency(request.currency());

        Organization updatedOrganization = organizationRepository.save(organization);

        log.info("Organization updated successfully. Id: {}", id);

        return OrganizationMapper.toResponse(updatedOrganization);
    }

    @Override
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public void delete(UUID id) {

        log.info("Deleting organization. Id: {}", id);

        Organization organization = getOrganizationById(id);

        organizationRepository.delete(organization);

        log.info("Organization deleted successfully. Id: {}", id);
    }

    private Organization getOrganizationById(UUID id) {

        return organizationRepository.findById(id)
                .orElseThrow(() -> {

                    log.warn("Organization not found. Id: {}", id);

                    return new ResourceNotFoundException("Organization not found.");
                });
    }

}