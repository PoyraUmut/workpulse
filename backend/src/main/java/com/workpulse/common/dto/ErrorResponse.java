package com.workpulse.common.dto;

import java.time.LocalDateTime;

public record ErrorResponse(

        boolean success,

        String message,

        LocalDateTime timestamp,

        String path

) {
}