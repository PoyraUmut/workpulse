package com.workpulse.leave.mapper;

import com.workpulse.employee.entity.Employee;
import com.workpulse.leave.dto.request.CreateLeaveRequest;
import com.workpulse.leave.dto.response.LeaveResponse;
import com.workpulse.leave.entity.LeaveRequest;
import com.workpulse.leave.enums.LeaveStatus;

import java.time.temporal.ChronoUnit;

public final class LeaveMapper {

    private LeaveMapper() {
    }

    public static LeaveRequest toEntity(
            CreateLeaveRequest request,
            Employee employee
    ) {

        LeaveRequest leave = new LeaveRequest();

        leave.setEmployee(employee);
        leave.setLeaveType(request.leaveType());
        leave.setStartDate(request.startDate());
        leave.setEndDate(request.endDate());

        leave.setTotalDays(
                Math.toIntExact(
                        ChronoUnit.DAYS.between(
                                request.startDate(),
                                request.endDate()
                        ) + 1
                )
        );

        leave.setReason(request.reason());
        leave.setStatus(LeaveStatus.PENDING);

        return leave;
    }

    public static LeaveResponse toResponse(
            LeaveRequest leave
    ) {

        Employee employee = leave.getEmployee();

        return new LeaveResponse(

                leave.getId(),

                employee.getId(),

                employee.getFirstName() + " " + employee.getLastName(),

                leave.getLeaveType(),

                leave.getStartDate(),

                leave.getEndDate(),

                leave.getTotalDays(),

                leave.getReason(),

                leave.getStatus(),

                leave.getApprovedBy() != null
                        ? leave.getApprovedBy().getId()
                        : null,

                leave.getApprovedBy() != null
                        ? leave.getApprovedBy().getFirstName() + " " + leave.getApprovedBy().getLastName()
                        : null,

                leave.getApprovedAt()

        );
    }

}