package com.workpulse.organizationSettings.service;

import com.workpulse.organizationSettings.dto.request.UpdateOrganizationSettingsRequest;
import com.workpulse.organizationSettings.dto.response.OrganizationSettingsResponse;

public interface OrganizationSettingsService {

    OrganizationSettingsResponse getSettings();

    OrganizationSettingsResponse update(UpdateOrganizationSettingsRequest request);

}