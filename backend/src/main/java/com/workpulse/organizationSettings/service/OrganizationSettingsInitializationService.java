package com.workpulse.organizationSettings.service;

import com.workpulse.organization.entity.Organization;

public interface OrganizationSettingsInitializationService {

    void initializeDefaultSettings(Organization organization);

}