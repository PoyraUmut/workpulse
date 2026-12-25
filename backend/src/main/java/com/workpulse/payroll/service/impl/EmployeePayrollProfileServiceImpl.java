package com.workpulse.payroll.service.impl;

import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.common.security.TenantService;
import com.workpulse.audit.enums.AuditAction;
import com.workpulse.audit.enums.AuditModule;
import com.workpulse.audit.service.AuditLogService;
import com.workpulse.employee.entity.Employee;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.payroll.dto.request.UpdateEmployeePayrollProfileRequest;
import com.workpulse.payroll.dto.response.EmployeePayrollProfileResponse;
import com.workpulse.payroll.entity.EmployeePayrollProfile;
import com.workpulse.payroll.repository.EmployeePayrollProfileRepository;
import com.workpulse.payroll.service.EmployeePayrollProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EmployeePayrollProfileServiceImpl implements EmployeePayrollProfileService {

    private final EmployeePayrollProfileRepository profileRepository;
    private final EmployeeRepository employeeRepository;
    private final TenantService tenantService;
    private final AuditLogService auditLogService;

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public EmployeePayrollProfileResponse get(UUID employeeId) {
        EmployeePayrollProfile profile = findOrCreate(employeeId);
        return toResponse(profile);
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public EmployeePayrollProfileResponse update(UUID employeeId, UpdateEmployeePayrollProfileRequest request) {
        EmployeePayrollProfile profile = findOrCreate(employeeId);
        profile.setInsuranceType(request.insuranceType());
        profile.setEmployerIncentive(request.employerIncentive());
        profile.setMealPaymentType(request.mealPaymentType());
        profile.setTransportPaymentType(request.transportPaymentType());
        profile.setWorkedDays(request.workedDays());
        profile.setMinimumWageExemptionEnabled(request.minimumWageExemptionEnabled());
        profile.setPreviousEmployerTaxYear(request.previousEmployerTaxYear());
        profile.setPreviousEmployerCumulativeTaxBase(money(request.previousEmployerCumulativeTaxBase()));
        profile.setPreviousEmployerTaxWithheldBeforeExemption(money(request.previousEmployerTaxWithheldBeforeExemption()));
        EmployeePayrollProfile saved = profileRepository.save(profile);
        auditLogService.log(AuditModule.PAYROLL, AuditAction.UPDATE, employeeId, "Employee statutory payroll profile updated.");
        return toResponse(saved);
    }

    private EmployeePayrollProfile findOrCreate(UUID employeeId) {
        UUID organizationId = tenantService.getOrganizationId();
        return profileRepository.findByEmployee_IdAndOrganization_Id(employeeId, organizationId)
                .orElseGet(() -> {
                    Employee employee = employeeRepository.findByIdAndOrganizationId(employeeId, organizationId)
                            .orElseThrow(() -> new ResourceNotFoundException("Employee not found."));
                    EmployeePayrollProfile profile = new EmployeePayrollProfile();
                    profile.setEmployee(employee);
                    profile.setOrganization(employee.getOrganization());
                    profile.setInsuranceType(EmployeePayrollProfile.InsuranceType.STANDARD_4A);
                    profile.setEmployerIncentive(EmployeePayrollProfile.EmployerIncentive.NONE);
                    profile.setMealPaymentType(EmployeePayrollProfile.MealPaymentType.CASH);
                    profile.setTransportPaymentType(EmployeePayrollProfile.TransportPaymentType.CASH);
                    profile.setWorkedDays(30);
                    profile.setMinimumWageExemptionEnabled(true);
                    profile.setPreviousEmployerCumulativeTaxBase(BigDecimal.ZERO);
                    profile.setPreviousEmployerTaxWithheldBeforeExemption(BigDecimal.ZERO);
                    return profileRepository.save(profile);
                });
    }

    private EmployeePayrollProfileResponse toResponse(EmployeePayrollProfile profile) {
        return new EmployeePayrollProfileResponse(
                profile.getInsuranceType(),
                profile.getEmployerIncentive(),
                profile.getMealPaymentType(),
                profile.getTransportPaymentType(),
                profile.getWorkedDays(),
                profile.getMinimumWageExemptionEnabled(),
                profile.getPreviousEmployerTaxYear(),
                profile.getPreviousEmployerCumulativeTaxBase(),
                profile.getPreviousEmployerTaxWithheldBeforeExemption()
        );
    }

    private BigDecimal money(BigDecimal value) {
        return value == null ? BigDecimal.ZERO.setScale(2) : value.setScale(2, java.math.RoundingMode.HALF_UP);
    }
}
