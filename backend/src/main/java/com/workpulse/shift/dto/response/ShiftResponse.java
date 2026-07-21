package com.workpulse.shift.dto.response;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

public record ShiftResponse(

        UUID id,

        String name,

        String description,

        LocalTime startTime,

        LocalTime endTime,

        Integer breakMinutes,

        Boolean active,

        LocalDateTime createdAt,

        LocalDateTime updatedAt

) {
}