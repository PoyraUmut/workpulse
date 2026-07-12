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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrganizationServiceImpl implements OrganizationService {

    private final OrganizationRepository organizationRepository;

    @Override
    public OrganizationResponse create(CreateOrganizationRequest request) {

        if (organizationRepository.existsByEmail(request.email())) {
            throw new BusinessException("Organization email already exists.");
        }

        Organization organization = OrganizationMapper.toEntity(request);

        Organization savedOrganization = organizationRepository.save(organization);

        return OrganizationMapper.toResponse(savedOrganization);
    }

    @Override
    public List<OrganizationResponse> findAll() {

        return organizationRepository.findAll()
                .stream()
                .map(OrganizationMapper::toResponse)
                .toList();
    }

    @Override
    public OrganizationResponse findById(UUID id) {

        Organization organization = organizationRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Organization not found."));

        return OrganizationMapper.toResponse(organization);
    }

    @Override
    public OrganizationResponse update(UUID id, UpdateOrganizationRequest request) {

        Organization organization = organizationRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Organization not found."));

        if (organizationRepository.existsByEmailAndIdNot(request.email(), id)) {
            throw new BusinessException("Organization email already exists.");
        }

        organization.setName(request.name());
        organization.setEmail(request.email());
        organization.setPhone(request.phone());
        organization.setTimezone(request.timezone());
        organization.setCurrency(request.currency());

        Organization updatedOrganization = organizationRepository.save(organization);

        return OrganizationMapper.toResponse(updatedOrganization);
    }

    @Override
    public void delete(UUID id) {

        Organization organization = organizationRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Organization not found."));

        organizationRepository.delete(organization);
    }
}