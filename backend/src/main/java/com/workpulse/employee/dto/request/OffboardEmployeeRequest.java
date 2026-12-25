package com.workpulse.employee.dto.request;

import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record OffboardEmployeeRequest(

        @PastOrPresent(message = "Termination date cannot be in the future.")
        LocalDate endDate,

        @Size(max = 500, message = "Termination reason cannot exceed 500 characters.")
        String reason

) {
}
