package com.workpulse.shift.service;

import com.workpulse.shift.dto.request.CreateShiftAssignmentRequest;
import com.workpulse.shift.dto.request.BulkCreateShiftAssignmentRequest;
import com.workpulse.shift.dto.request.UpdateShiftAssignmentRequest;
import com.workpulse.shift.dto.response.ShiftAssignmentResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.time.LocalDate;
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

    List<ShiftAssignmentResponse> findCalendar(LocalDate startDate, LocalDate endDate);

    List<ShiftAssignmentResponse> findCalendarForEmployee(UUID employeeId, LocalDate startDate, LocalDate endDate);

    List<ShiftAssignmentResponse> findMyCalendar(LocalDate startDate, LocalDate endDate);
}