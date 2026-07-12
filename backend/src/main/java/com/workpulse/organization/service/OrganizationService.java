package com.workpulse.organization.service;

import com.workpulse.organization.dto.request.CreateOrganizationRequest;
import com.workpulse.organization.dto.request.UpdateOrganizationRequest;
import com.workpulse.organization.dto.response.OrganizationResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface OrganizationService {

    OrganizationResponse create(CreateOrganizationRequest request);

    Page<OrganizationResponse> findAll(Pageable pageable);

    OrganizationResponse findById(UUID id);

    OrganizationResponse update(UUID id, UpdateOrganizationRequest request);

    void delete(UUID id);

}