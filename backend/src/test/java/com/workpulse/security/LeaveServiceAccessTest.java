package com.workpulse.security;

import com.workpulse.leave.dto.request.AdjustLeaveBalanceRequest;
import com.workpulse.leave.dto.request.CreateLeaveRequest;
import com.workpulse.leave.dto.request.CreateOwnLeaveRequest;
import com.workpulse.leave.service.impl.LeaveServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LeaveServiceAccessTest {

    @Test
    void employeeSelfServiceOperationsShouldRequireEmployeeRole() throws Exception {
        assertRole("createForCurrentEmployee", new Class<?>[]{CreateOwnLeaveRequest.class}, "hasRole('EMPLOYEE')");
        assertRole("findForCurrentEmployee", new Class<?>[]{Pageable.class}, "hasRole('EMPLOYEE')");
        assertRole("cancelOwn", new Class<?>[]{UUID.class}, "hasRole('EMPLOYEE')");
        assertRole("getCurrentBalance", new Class<?>[]{}, "hasRole('EMPLOYEE')");
    }

    @Test
    void administrativeLeaveOperationsShouldRequireExpectedRoles() throws Exception {
        assertRole("create", new Class<?>[]{CreateLeaveRequest.class}, "hasAnyRole('SUPER_ADMIN', 'ADMIN')");
        assertRole("findAll", new Class<?>[]{Pageable.class}, "hasAnyRole('SUPER_ADMIN', 'ADMIN', 'MANAGER')");
        assertRole("findById", new Class<?>[]{UUID.class}, "hasAnyRole('SUPER_ADMIN', 'ADMIN', 'MANAGER')");
        assertRole("approve", new Class<?>[]{UUID.class}, "hasAnyRole('SUPER_ADMIN', 'ADMIN', 'MANAGER')");
        assertRole("reject", new Class<?>[]{UUID.class}, "hasAnyRole('SUPER_ADMIN', 'ADMIN', 'MANAGER')");
        assertRole("adjustBalance", new Class<?>[]{UUID.class, AdjustLeaveBalanceRequest.class}, "hasRole('ADMIN')");
    }

    private void assertRole(String methodName, Class<?>[] parameterTypes, String expected) throws Exception {
        PreAuthorize authorization = LeaveServiceImpl.class.getMethod(methodName, parameterTypes)
                .getAnnotation(PreAuthorize.class);
        assertEquals(expected, authorization.value(), methodName);
    }
}
