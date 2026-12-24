package com.workpulse.leave.service;

import com.workpulse.employee.entity.Employee;
import com.workpulse.leave.entity.LeaveRequest;
import com.workpulse.leave.dto.response.LeaveBalanceResponse;

public interface LeaveBalanceService {

    LeaveBalanceResponse getCurrentBalance(Employee employee);

    void recordUsage(LeaveRequest leave);

    void reverseUsage(LeaveRequest leave);

    LeaveBalanceResponse adjustBalance(Employee employee, int daysDelta, String reason);
}
