package com.workpulse.shift.service;

import com.workpulse.shift.dto.request.CreateShiftAssignmentRequest;
import com.workpulse.shift.dto.request.BulkCreateShiftAssignmentRequest;
import com.workpulse.shift.dto.request.UpdateShiftAssignmentRequest;
import com.workpulse.shift.dto.response.ShiftAssignmentResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.UUID;

public interface ShiftAssignmentService {

    List<ShiftAssignmentResponse> assign(CreateShiftAssignmentRequest request);

    List<ShiftAssignmentResponse> assignBulk(BulkCreateShiftAssignmentRequest request);

    ShiftAssignmentResponse update(UUID assignmentId, UpdateShiftAssignmentRequest request);

    void cancel(UUID assignmentId);

    Page<ShiftAssignmentResponse> findMine(Pageable pageable);

    Page<ShiftAssignmentResponse> findForEmployee(UUID employeeId, Pageable pageable);

    Page<ShiftAssignmentResponse> findAll(Pageable pageable);

    Page<ShiftAssignmentResponse> findHistory(Pageable pageable);
}