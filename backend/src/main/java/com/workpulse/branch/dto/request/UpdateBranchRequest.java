package com.workpulse.branch.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateBranchRequest(
        @NotBlank(message = "Branch name is required.")
        @Size(max = 100)
        String name,
        @Size(max = 255)
        String address,
        @Size(max = 20)
        String phone
) {
}
