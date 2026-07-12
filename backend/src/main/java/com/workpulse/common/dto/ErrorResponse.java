package com.workpulse.common.dto;

import java.time.LocalDateTime;
import java.util.Map;

public record ErrorResponse(

        boolean success,

        String message,

        LocalDateTime timestamp,

        String path,

        Map<String, String> errors

) {

    public ErrorResponse(
            boolean success,
            String message,
            LocalDateTime timestamp,
            String path
    ) {
        this(
                success,
                message,
                timestamp,
                path,
                null
        );
    }

}