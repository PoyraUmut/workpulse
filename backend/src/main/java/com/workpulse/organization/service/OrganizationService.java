package com.workpulse.organization.service;

import com.workpulse.organization.dto.request.CreateOrganizationRequest;
import com.workpulse.organization.dto.response.OrganizationResponse;

import java.util.List;

public interface OrganizationService {

    OrganizationResponse create(CreateOrganizationRequest request);

    List<OrganizationResponse> findAll();

}