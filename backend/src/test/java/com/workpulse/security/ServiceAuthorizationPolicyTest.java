package com.workpulse.security;

import com.workpulse.holiday.dto.request.CreateHolidayRequest;
import com.workpulse.holiday.dto.request.UpdateHolidayRequest;
import com.workpulse.holiday.service.impl.HolidayServiceImpl;
import com.workpulse.organization.dto.request.CreateOrganizationRequest;
import com.workpulse.organization.dto.request.UpdateOrganizationRequest;
import com.workpulse.organization.service.impl.OrganizationServiceImpl;
import com.workpulse.organizationSettings.dto.request.UpdateOrganizationSettingsRequest;
import com.workpulse.organizationSettings.service.impl.OrganizationSettingsServiceImpl;
import com.workpulse.performance.dto.request.CreatePerformanceReviewRequest;
import com.workpulse.performance.service.impl.PerformanceReviewServiceImpl;
import com.workpulse.permission.dto.request.CreatePermissionRequest;
import com.workpulse.permission.dto.request.UpdatePermissionRequest;
import com.workpulse.permission.service.impl.PermissionServiceImpl;
import com.workpulse.role.dto.request.CreateRoleRequest;
import com.workpulse.role.dto.request.UpdateRoleRequest;
import com.workpulse.role.service.impl.RoleServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;

import java.lang.reflect.Method;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class ServiceAuthorizationPolicyTest {

    @Test
    void organizationAdministration_shouldBeRestrictedToSuperAdmins() throws Exception {
        assertPolicy(OrganizationServiceImpl.class, "create", "hasRole('SUPER_ADMIN')", CreateOrganizationRequest.class);
        assertPolicy(OrganizationServiceImpl.class, "findAll", "hasRole('SUPER_ADMIN')", Pageable.class);
        assertPolicy(OrganizationServiceImpl.class, "findById", "hasRole('SUPER_ADMIN')", UUID.class);
        assertPolicy(OrganizationServiceImpl.class, "update", "hasRole('SUPER_ADMIN')", UUID.class, UpdateOrganizationRequest.class);
        assertPolicy(OrganizationServiceImpl.class, "delete", "hasRole('SUPER_ADMIN')", UUID.class);
    }

    @Test
    void roleAdministration_shouldBeRestrictedToOrganizationAdmins() throws Exception {
        assertPolicy(RoleServiceImpl.class, "create", "hasAnyRole('SUPER_ADMIN', 'ADMIN')", CreateRoleRequest.class);
        assertPolicy(RoleServiceImpl.class, "findAll", "hasAnyRole('SUPER_ADMIN', 'ADMIN')", Pageable.class);
        assertPolicy(RoleServiceImpl.class, "findById", "hasAnyRole('SUPER_ADMIN', 'ADMIN')", UUID.class);
        assertPolicy(RoleServiceImpl.class, "update", "hasAnyRole('SUPER_ADMIN', 'ADMIN')", UUID.class, UpdateRoleRequest.class);
        assertPolicy(RoleServiceImpl.class, "delete", "hasAnyRole('SUPER_ADMIN', 'ADMIN')", UUID.class);
    }

    @Test
    void permissionMutations_shouldBeRestrictedToSuperAdmins() throws Exception {
        assertPolicy(PermissionServiceImpl.class, "create", "hasRole('SUPER_ADMIN')", CreatePermissionRequest.class);
        assertPolicy(PermissionServiceImpl.class, "update", "hasRole('SUPER_ADMIN')", UUID.class, UpdatePermissionRequest.class);
        assertPolicy(PermissionServiceImpl.class, "delete", "hasRole('SUPER_ADMIN')", UUID.class);
    }

    @Test
    void performanceReviewOperations_shouldBeRestrictedToOrganizationAdmins() throws Exception {
        assertPolicy(PerformanceReviewServiceImpl.class, "create", "hasAnyRole('SUPER_ADMIN', 'ADMIN')", CreatePerformanceReviewRequest.class);
        assertPolicy(PerformanceReviewServiceImpl.class, "getById", "hasAnyRole('SUPER_ADMIN', 'ADMIN')", UUID.class);
        assertPolicy(PerformanceReviewServiceImpl.class, "getAll", "hasAnyRole('SUPER_ADMIN', 'ADMIN')", Pageable.class);
        assertPolicy(PerformanceReviewServiceImpl.class, "submit", "hasAnyRole('SUPER_ADMIN', 'ADMIN')", UUID.class);
        assertPolicy(PerformanceReviewServiceImpl.class, "complete", "hasAnyRole('SUPER_ADMIN', 'ADMIN')", UUID.class);
    }

    @Test
    void holidayMutations_shouldBeRestrictedToOrganizationAdminsAndReadsToMembers() throws Exception {
        assertPolicy(HolidayServiceImpl.class, "create", "hasAnyRole('SUPER_ADMIN', 'ADMIN')", CreateHolidayRequest.class);
        assertPolicy(HolidayServiceImpl.class, "findAll", "hasAnyRole('SUPER_ADMIN', 'ADMIN', 'MANAGER', 'EMPLOYEE')", Pageable.class);
        assertPolicy(HolidayServiceImpl.class, "findById", "hasAnyRole('SUPER_ADMIN', 'ADMIN', 'MANAGER', 'EMPLOYEE')", UUID.class);
        assertPolicy(HolidayServiceImpl.class, "update", "hasAnyRole('SUPER_ADMIN', 'ADMIN')", UUID.class, UpdateHolidayRequest.class);
        assertPolicy(HolidayServiceImpl.class, "delete", "hasAnyRole('SUPER_ADMIN', 'ADMIN')", UUID.class);
    }

    @Test
    void organizationSettings_shouldAllowMemberReadsAndRestrictUpdatesToAdmins() throws Exception {
        assertPolicy(OrganizationSettingsServiceImpl.class, "getSettings", "hasAnyRole('SUPER_ADMIN', 'ADMIN', 'MANAGER', 'EMPLOYEE')");
        assertPolicy(OrganizationSettingsServiceImpl.class, "update", "hasAnyRole('SUPER_ADMIN', 'ADMIN')", UpdateOrganizationSettingsRequest.class);
    }

    private void assertPolicy(Class<?> serviceType, String methodName, String expected, Class<?>... parameterTypes) throws Exception {
        Method method = serviceType.getMethod(methodName, parameterTypes);
        PreAuthorize policy = method.getAnnotation(PreAuthorize.class);
        assertNotNull(policy, serviceType.getSimpleName() + "." + methodName + " must declare an authorization policy");
        assertEquals(expected, policy.value());
    }
}
