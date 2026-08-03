package com.workpulse.holiday.service;

import com.workpulse.holiday.dto.request.CreateHolidayRequest;
import com.workpulse.holiday.dto.request.UpdateHolidayRequest;
import com.workpulse.holiday.dto.response.HolidayResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface HolidayService {

    HolidayResponse create(CreateHolidayRequest request);

    Page<HolidayResponse> findAll(Pageable pageable);

    HolidayResponse findById(UUID id);

    HolidayResponse update(
            UUID id,
            UpdateHolidayRequest request
    );

    void delete(UUID id);

}