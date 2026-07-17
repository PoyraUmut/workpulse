package com.workpulse.leave.mapper;

import com.workpulse.employee.entity.Employee;
import com.workpulse.leave.dto.request.CreateLeaveRequest;
import com.workpulse.leave.dto.response.LeaveResponse;
import com.workpulse.leave.entity.LeaveRequest;
import com.workpulse.leave.enums.LeaveStatus;

import java.time.temporal.ChronoUnit;

public class LeaveMapper {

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
                (int) ChronoUnit.DAYS.between(
                        request.startDate(),
                        request.endDate()
                ) + 1
        );

        leave.setReason(request.reason());

        leave.setStatus(LeaveStatus.PENDING);

        return leave;
    }

    public static LeaveResponse toResponse(
            LeaveRequest leave
    ) {

        return new LeaveResponse(

                leave.getId(),

                leave.getEmployee().getId(),

                leave.getEmployee().getFirstName()
                        + " "
                        + leave.getEmployee().getLastName(),

                leave.getLeaveType(),

                leave.getStartDate(),

                leave.getEndDate(),

                leave.getTotalDays(),

                leave.getReason(),

                leave.getStatus()

        );
    }

}