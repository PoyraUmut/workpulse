package com.workpulse.subscription.dto.request;

import com.workpulse.subscription.enums.BillingPeriod;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record SubmitSubscriptionPaymentRequest(
        @NotBlank @Size(max = 30) @Pattern(regexp = "(?i)^(?!TRIAL$)[A-Za-z0-9_-]{2,30}$", message = "Geçerli bir ücretli paket kodu girin.") String planCode,
        @NotNull BillingPeriod billingPeriod,
        @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal amount,
        @NotBlank @Size(max = 100) String transferReference,
        @Size(max = 500) String note
) {
}
