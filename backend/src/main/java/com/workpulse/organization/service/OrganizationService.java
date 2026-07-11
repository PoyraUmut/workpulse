package com.workpulse.organization.service;

import com.workpulse.organization.dto.request.CreateOrganizationRequest;
import com.workpulse.organization.dto.response.OrganizationResponse;

public interface OrganizationService {

    OrganizationResponse create(CreateOrganizationRequest request);

}