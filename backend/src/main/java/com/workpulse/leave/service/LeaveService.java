package com.workpulse.leave.service;

import com.workpulse.leave.dto.request.CreateLeaveRequest;
import com.workpulse.leave.dto.request.CreateOwnLeaveRequest;
import com.workpulse.leave.dto.request.AdjustLeaveBalanceRequest;
import com.workpulse.leave.dto.response.LeaveResponse;
import com.workpulse.leave.dto.response.LeaveBalanceResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface LeaveService {

    LeaveResponse create(CreateLeaveRequest request);

    LeaveResponse createForCurrentEmployee(CreateOwnLeaveRequest request);

    Page<LeaveResponse> findForCurrentEmployee(Pageable pageable);

    Page<LeaveResponse> findAll(Pageable pageable);

    LeaveResponse findById(UUID id);

    LeaveResponse approve(UUID id);

    LeaveResponse reject(UUID id);

    LeaveResponse cancelOwn(UUID id);

    LeaveBalanceResponse getCurrentBalance();

    LeaveBalanceResponse adjustBalance(UUID employeeId, AdjustLeaveBalanceRequest request);

}