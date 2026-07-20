package com.workpulse.common.security;

import com.workpulse.auth.enums.UserRole;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.organization.entity.Organization;
import com.workpulse.organization.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TenantService {

    private final OrganizationRepository organizationRepository;

    public TenantInfo getCurrentUser() {
        return TenantContext.getCurrentUser();
    }

    public UUID getUserId() {
        return getCurrentUser().userId();
    }

    public UUID getOrganizationId() {
        return getCurrentUser().organizationId();
    }

    public String getEmail() {
        return getCurrentUser().email();
    }

    public UserRole getRole() {
        return getCurrentUser().role();
    }

    public Organization getCurrentOrganization() {

        return organizationRepository.findById(getOrganizationId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Organization not found."));
    }

}