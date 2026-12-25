package com.workpulse.employee.dto.request;

import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record OffboardEmployeeRequest(

        LocalDate endDate,

        @Size(max = 500, message = "Termination reason cannot exceed 500 characters.")
        String reason

) {
}
