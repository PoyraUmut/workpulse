package com.workpulse.organization.service;

import com.workpulse.organization.dto.request.CreateOrganizationRequest;
import com.workpulse.organization.dto.request.UpdateOrganizationRequest;
import com.workpulse.organization.dto.response.OrganizationResponse;

import java.util.List;
import java.util.UUID;

public interface OrganizationService {

    OrganizationResponse create(CreateOrganizationRequest request);

    List<OrganizationResponse> findAll();

    OrganizationResponse findById(UUID id);

    OrganizationResponse update(UUID id, UpdateOrganizationRequest request);

    void delete(UUID id);

}