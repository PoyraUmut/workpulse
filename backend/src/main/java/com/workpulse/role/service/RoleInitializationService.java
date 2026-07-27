package com.workpulse.role.service;

import com.workpulse.organization.entity.Organization;

public interface RoleInitializationService {

    void initializeDefaultRoles(Organization organization);

}