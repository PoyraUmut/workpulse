package com.workpulse.organization.service.impl;

import com.workpulse.common.exception.BusinessException;
import com.workpulse.organization.dto.request.CreateOrganizationRequest;
import com.workpulse.organization.dto.response.OrganizationResponse;
import com.workpulse.organization.entity.Organization;
import com.workpulse.organization.mapper.OrganizationMapper;
import com.workpulse.organization.repository.OrganizationRepository;
import com.workpulse.organization.service.OrganizationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class OrganizationServiceImpl implements OrganizationService {

    private final OrganizationRepository organizationRepository;

    @Override
    public List<OrganizationResponse> findAll() {

        return organizationRepository.findAll()
                .stream()
                .map(OrganizationMapper::toResponse)
                .toList();
    }

    @Override
    public OrganizationResponse create(CreateOrganizationRequest request) {

        if (organizationRepository.existsByEmail(request.email())) {
            throw new BusinessException("Organization email already exists.");
        }

        Organization organization = OrganizationMapper.toEntity(request);

        Organization savedOrganization = organizationRepository.save(organization);

        return OrganizationMapper.toResponse(savedOrganization);
    }

}