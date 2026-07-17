package com.workpulse.dashboard.service.impl;

import com.workpulse.attendance.repository.AttendanceRepository;
import com.workpulse.dashboard.dto.DashboardResponse;
import com.workpulse.dashboard.service.DashboardService;
import com.workpulse.department.repository.DepartmentRepository;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.leave.enums.LeaveStatus;
import com.workpulse.leave.repository.LeaveRepository;
import com.workpulse.organization.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private final OrganizationRepository organizationRepository;
    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private final LeaveRepository leaveRepository;
    private final AttendanceRepository attendanceRepository;

    @Override
    public DashboardResponse getDashboard() {

        long totalOrganizations = organizationRepository.count();

        long totalDepartments = departmentRepository.count();

        long totalEmployees = employeeRepository.count();

        long pendingLeaves = leaveRepository.countByStatus(LeaveStatus.PENDING);

        long approvedLeaves = leaveRepository.countByStatus(LeaveStatus.APPROVED);

        long rejectedLeaves = leaveRepository.countByStatus(LeaveStatus.REJECTED);

        long todayAttendances =
                attendanceRepository.countByWorkDate(LocalDate.now());

        long absentEmployees =
                totalEmployees - todayAttendances;

        return new DashboardResponse(
                totalOrganizations,
                totalDepartments,
                totalEmployees,
                pendingLeaves,
                approvedLeaves,
                rejectedLeaves,
                todayAttendances,
                absentEmployees
        );
    }
}