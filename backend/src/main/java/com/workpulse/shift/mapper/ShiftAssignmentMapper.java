package com.workpulse.shift.mapper;

import com.workpulse.shift.dto.response.ShiftAssignmentResponse;
import com.workpulse.shift.entity.ShiftAssignment;

public class ShiftAssignmentMapper {

    private ShiftAssignmentMapper() {
    }

    public static ShiftAssignmentResponse toResponse(ShiftAssignment assignment) {
        return new ShiftAssignmentResponse(
                assignment.getId(),
                assignment.getEmployee().getId(),
                assignment.getEmployee().getFullName(),
                assignment.getShift().getId(),
                assignment.getShift().getName(),
                assignment.getStartAt(),
                assignment.getEndAt(),
                assignment.getBreakMinutes() == null ? assignment.getShift().getBreakMinutes() : assignment.getBreakMinutes(),
                assignment.getActive()
        );
    }
}