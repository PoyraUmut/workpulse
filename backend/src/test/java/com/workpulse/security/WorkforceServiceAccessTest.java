package com.workpulse.security;

import com.workpulse.attendance.dto.request.CheckInRequest;
import com.workpulse.attendance.dto.request.CheckOutRequest;
import com.workpulse.attendance.dto.request.RecoverAttendanceRequest;
import com.workpulse.attendance.service.impl.AttendanceServiceImpl;
import com.workpulse.payroll.service.impl.PayrollServiceImpl;
import com.workpulse.shift.dto.request.CreateShiftRequest;
import com.workpulse.shift.dto.request.UpdateShiftRequest;
import com.workpulse.shift.service.impl.ShiftServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WorkforceServiceAccessTest {

    @Test
    void attendanceSelfServiceAndAdministrativeOperationsShouldHaveExpectedRoles() throws Exception {
        assertRole(AttendanceServiceImpl.class, "checkIn", new Class<?>[]{CheckInRequest.class},
                "hasAnyRole('ADMIN', 'MANAGER', 'EMPLOYEE')");
        assertRole(AttendanceServiceImpl.class, "checkOut", new Class<?>[]{CheckOutRequest.class},
                "hasAnyRole('ADMIN', 'MANAGER', 'EMPLOYEE')");
        assertRole(AttendanceServiceImpl.class, "checkInForCurrentEmployee", new Class<?>[]{},
                "hasAnyRole('MANAGER', 'EMPLOYEE')");
        assertRole(AttendanceServiceImpl.class, "checkOutForCurrentEmployee", new Class<?>[]{},
                "hasAnyRole('MANAGER', 'EMPLOYEE')");
        assertRole(AttendanceServiceImpl.class, "findForCurrentEmployee", new Class<?>[]{Pageable.class},
                "hasAnyRole('EMPLOYEE', 'MANAGER')");
        assertRole(AttendanceServiceImpl.class, "findAll", new Class<?>[]{Pageable.class},
                "hasAnyRole('ADMIN', 'MANAGER')");
        assertRole(AttendanceServiceImpl.class, "recoverOpenAttendance",
                new Class<?>[]{UUID.class, RecoverAttendanceRequest.class}, "hasAnyRole('ADMIN', 'MANAGER')");
        assertRole(AttendanceServiceImpl.class, "approveOvertime", new Class<?>[]{UUID.class},
                "hasAnyRole('ADMIN', 'MANAGER')");
        assertRole(AttendanceServiceImpl.class, "rejectOvertime", new Class<?>[]{UUID.class},
                "hasAnyRole('ADMIN', 'MANAGER')");
    }

    @Test
    void shiftManagementShouldBeRestrictedWhileShiftReadsRemainAvailableToEmployees() throws Exception {
        assertRole(ShiftServiceImpl.class, "create", new Class<?>[]{CreateShiftRequest.class},
                "hasAnyRole('ADMIN', 'MANAGER')");
        assertRole(ShiftServiceImpl.class, "findAll", new Class<?>[]{Pageable.class},
                "hasAnyRole('ADMIN', 'MANAGER', 'EMPLOYEE')");
        assertRole(ShiftServiceImpl.class, "findById", new Class<?>[]{UUID.class},
                "hasAnyRole('ADMIN', 'MANAGER', 'EMPLOYEE')");
        assertRole(ShiftServiceImpl.class, "update", new Class<?>[]{UUID.class, UpdateShiftRequest.class},
                "hasAnyRole('ADMIN', 'MANAGER')");
        assertRole(ShiftServiceImpl.class, "delete", new Class<?>[]{UUID.class},
                "hasAnyRole('ADMIN', 'MANAGER')");
    }

    @Test
    void payrollManagementAndSelfServiceShouldRemainSeparated() throws Exception {
        assertRole(PayrollServiceImpl.class, "create", new Class<?>[]{com.workpulse.payroll.dto.request.CreatePayrollRequest.class},
                "hasAnyRole('ADMIN')");
        assertRole(PayrollServiceImpl.class, "getAll", new Class<?>[]{Pageable.class}, "hasAnyRole('ADMIN')");
        assertRole(PayrollServiceImpl.class, "getById", new Class<?>[]{UUID.class}, "hasAnyRole('ADMIN')");
        assertRole(PayrollServiceImpl.class, "getMine", new Class<?>[]{Pageable.class},
                "hasAnyRole('EMPLOYEE', 'MANAGER')");
        assertRole(PayrollServiceImpl.class, "approve", new Class<?>[]{UUID.class}, "hasAnyRole('ADMIN')");
        assertRole(PayrollServiceImpl.class, "pay", new Class<?>[]{UUID.class}, "hasAnyRole('ADMIN')");
    }

    private void assertRole(Class<?> serviceClass, String methodName, Class<?>[] parameterTypes, String expected)
            throws Exception {
        PreAuthorize authorization = serviceClass.getMethod(methodName, parameterTypes)
                .getAnnotation(PreAuthorize.class);
        assertEquals(expected, authorization.value(), serviceClass.getSimpleName() + "." + methodName);
    }
}
