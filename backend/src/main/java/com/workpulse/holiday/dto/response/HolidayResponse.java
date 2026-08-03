package com.workpulse.holiday.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public record HolidayResponse(

        UUID id,

        String name,

        LocalDate date,

        String description,

        Boolean recurring,

        LocalDateTime createdAt,

        LocalDateTime updatedAt

) {
}