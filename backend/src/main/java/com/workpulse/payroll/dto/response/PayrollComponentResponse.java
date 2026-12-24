package com.workpulse.payroll.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor
public class PayrollComponentResponse {

    private String code;
    private String label;
    private String type;
    private BigDecimal amount;
}
