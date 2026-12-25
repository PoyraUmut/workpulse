package com.workpulse.security;

import com.workpulse.report.service.impl.AttendanceReportServiceImpl;
import com.workpulse.report.service.impl.DashboardReportServiceImpl;
import com.workpulse.report.service.impl.DepartmentReportServiceImpl;
import com.workpulse.report.service.impl.EmployeeReportServiceImpl;
import com.workpulse.report.service.impl.LeaveReportServiceImpl;
import com.workpulse.report.service.impl.PayrollReportServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OrganizationReportAccessTest {

    @Test
    void organizationWideReportsShouldRequireAdministratorRole() throws Exception {
        assertAdminOnly(AttendanceReportServiceImpl.class, "getAttendanceSummary");
        assertAdminOnly(DashboardReportServiceImpl.class, "getDashboardReport");
        assertAdminOnly(DepartmentReportServiceImpl.class, "getDepartmentSummary");
        assertAdminOnly(EmployeeReportServiceImpl.class, "getEmployeeSummary");
        assertAdminOnly(LeaveReportServiceImpl.class, "getLeaveSummary");
        assertAdminOnly(PayrollReportServiceImpl.class, "getPayrollSummary");
    }

    private void assertAdminOnly(Class<?> serviceClass, String methodName) throws Exception {
        PreAuthorize authorization = serviceClass
                .getMethod(methodName)
                .getAnnotation(PreAuthorize.class);

        assertEquals("hasRole('ADMIN')", authorization.value(), serviceClass.getSimpleName());
    }
}
