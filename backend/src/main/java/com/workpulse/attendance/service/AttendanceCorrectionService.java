package com.workpulse.attendance.service;

import com.workpulse.attendance.dto.request.CreateAttendanceCorrectionRequest;
import com.workpulse.attendance.dto.response.AttendanceCorrectionResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface AttendanceCorrectionService {

    AttendanceCorrectionResponse submit(CreateAttendanceCorrectionRequest request);

    Page<AttendanceCorrectionResponse> findMine(Pageable pageable);

    Page<AttendanceCorrectionResponse> findPending(Pageable pageable);

    AttendanceCorrectionResponse approve(UUID requestId, String decisionNote);

    AttendanceCorrectionResponse reject(UUID requestId, String decisionNote);
}