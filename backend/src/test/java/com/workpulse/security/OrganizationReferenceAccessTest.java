package com.workpulse.security;

import com.workpulse.branch.service.impl.BranchServiceImpl;
import com.workpulse.department.service.impl.DepartmentServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OrganizationReferenceAccessTest {

    @Test
    void branchListingShouldBeRestrictedToAdministrators() throws Exception {
        PreAuthorize authorization = BranchServiceImpl.class
                .getMethod("findAll", Pageable.class)
                .getAnnotation(PreAuthorize.class);

        assertEquals("hasAnyRole('SUPER_ADMIN', 'ADMIN')", authorization.value());
    }

    @Test
    void departmentReadsShouldBeRestrictedToAdministrators() throws Exception {
        PreAuthorize listAuthorization = DepartmentServiceImpl.class
                .getMethod("findAll", Pageable.class)
                .getAnnotation(PreAuthorize.class);
        PreAuthorize detailAuthorization = DepartmentServiceImpl.class
                .getMethod("findById", UUID.class)
                .getAnnotation(PreAuthorize.class);

        assertEquals("hasAnyRole('SUPER_ADMIN', 'ADMIN')", listAuthorization.value());
        assertEquals("hasAnyRole('SUPER_ADMIN', 'ADMIN')", detailAuthorization.value());
    }
}
