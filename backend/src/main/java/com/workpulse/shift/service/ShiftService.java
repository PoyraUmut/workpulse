package com.workpulse.shift.service;

import com.workpulse.shift.dto.request.CreateShiftRequest;
import com.workpulse.shift.dto.request.UpdateShiftRequest;
import com.workpulse.shift.dto.response.ShiftResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface ShiftService {

    ShiftResponse create(CreateShiftRequest request);

    Page<ShiftResponse> findAll(Pageable pageable);

    ShiftResponse findById(UUID id);

    ShiftResponse update(UUID id, UpdateShiftRequest request);

    void delete(UUID id);

}