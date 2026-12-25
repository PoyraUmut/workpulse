package com.workpulse.payroll.service;

import com.workpulse.payroll.entity.Payroll;
import com.workpulse.payroll.entity.PayrollStatutorySnapshot;

public interface PayrollStatutoryService {
    PayrollStatutorySnapshot calculateAndSave(Payroll payroll, Integer workedDays);
}
