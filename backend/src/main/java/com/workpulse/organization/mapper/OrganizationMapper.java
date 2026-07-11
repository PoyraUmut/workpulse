package com.workpulse.organization.mapper;

import com.workpulse.organization.dto.request.CreateOrganizationRequest;
import com.workpulse.organization.dto.response.OrganizationResponse;
import com.workpulse.organization.entity.Organization;
import com.workpulse.organization.enums.OrganizationStatus;

public final class OrganizationMapper {

    private OrganizationMapper() {
    }

    public static Organization toEntity(CreateOrganizationRequest request) {

        Organization organization = new Organization();

        organization.setName(request.name());
        organization.setEmail(request.email());
        organization.setPhone(request.phone());
        organization.setTimezone(request.timezone());
        organization.setCurrency(request.currency());
        organization.setStatus(OrganizationStatus.ACTIVE);

        return organization;
    }

    public static OrganizationResponse toResponse(Organization organization) {

        return new OrganizationResponse(
                organization.getId(),
                organization.getName(),
                organization.getEmail(),
                organization.getPhone(),
                organization.getTimezone(),
                organization.getCurrency(),
                organization.getStatus(),
                organization.getCreatedAt(),
                organization.getUpdatedAt()
        );
    }

}