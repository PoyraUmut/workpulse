package com.workpulse.security;

import com.workpulse.employee.dto.request.CreateEmployeeRequest;
import com.workpulse.employee.dto.request.UpdateEmployeeRequest;
import com.workpulse.employee.service.impl.EmployeeServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EmployeeServiceAccessTest {

    @Test
    void employeeDirectoryAndLifecycleOperationsShouldRequireAdministratorRole() throws Exception {
        assertRole("create", new Class<?>[]{CreateEmployeeRequest.class}, "hasAnyRole('SUPER_ADMIN', 'ADMIN')");
        assertRole("findAll", new Class<?>[]{Pageable.class}, "hasAnyRole('SUPER_ADMIN', 'ADMIN')");
        assertRole("findById", new Class<?>[]{UUID.class}, "hasAnyRole('SUPER_ADMIN', 'ADMIN')");
        assertRole("update", new Class<?>[]{UUID.class, UpdateEmployeeRequest.class}, "hasAnyRole('SUPER_ADMIN', 'ADMIN')");
        assertRole("offboard", new Class<?>[]{UUID.class}, "hasAnyRole('SUPER_ADMIN', 'ADMIN')");
        assertRole("delete", new Class<?>[]{UUID.class}, "hasRole('SUPER_ADMIN')");
    }

    @Test
    void managerTeamDirectoryShouldRequireManagerRole() throws Exception {
        assertRole("findMyTeam", new Class<?>[]{Pageable.class}, "hasRole('MANAGER')");
    }

    private void assertRole(String methodName, Class<?>[] parameterTypes, String expected) throws Exception {
        PreAuthorize authorization = EmployeeServiceImpl.class.getMethod(methodName, parameterTypes)
                .getAnnotation(PreAuthorize.class);
        assertEquals(expected, authorization.value(), methodName);
    }
}
