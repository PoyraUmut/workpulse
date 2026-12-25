package com.workpulse.employee.dto.response;

import java.time.LocalDate;
import java.util.UUID;

public record EmployeeEmploymentPeriodResponse(
        UUID id,
        LocalDate startDate,
        LocalDate endDate,
        String terminationReason,
        Boolean endDateEstimated,
        Boolean current
) {
}
