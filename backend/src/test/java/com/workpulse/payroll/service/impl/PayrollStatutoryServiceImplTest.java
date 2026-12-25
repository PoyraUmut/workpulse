package com.workpulse.payroll.service.impl;

import com.workpulse.employee.entity.Employee;
import com.workpulse.attendance.repository.AttendanceRepository;
import com.workpulse.organization.entity.Organization;
import com.workpulse.payroll.entity.EmployeePayrollProfile;
import com.workpulse.payroll.entity.Payroll;
import com.workpulse.payroll.entity.PayrollLegalParameter;
import com.workpulse.payroll.entity.PayrollStatutorySnapshot;
import com.workpulse.payroll.entity.PayrollTaxBracket;
import com.workpulse.payroll.repository.EmployeePayrollProfileRepository;
import com.workpulse.payroll.repository.PayrollLegalParameterRepository;
import com.workpulse.payroll.repository.PayrollStatutorySnapshotRepository;
import com.workpulse.payroll.repository.PayrollTaxBracketRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import com.workpulse.common.exception.BusinessException;
import static org.junit.jupiter.api.Assertions.assertThrows;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.doReturn;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PayrollStatutoryServiceImplTest {

    @Mock
    private AttendanceRepository attendanceRepository;

    @Mock
    private EmployeePayrollProfileRepository profileRepository;

    @Mock
    private PayrollLegalParameterRepository legalParameterRepository;

    @Mock
    private PayrollTaxBracketRepository taxBracketRepository;

    @Mock
    private PayrollStatutorySnapshotRepository snapshotRepository;

    @Mock
    private Employee employee;

    @Mock
    private Organization organization;

    @InjectMocks
    private PayrollStatutoryServiceImpl service;

    private UUID employeeId;
    private UUID organizationId;
    private EmployeePayrollProfile profile;
    private PayrollLegalParameter rules;

    @BeforeEach
    void setUp() {
        employeeId = UUID.randomUUID();
        organizationId = UUID.randomUUID();
        when(employee.getId()).thenReturn(employeeId);
        when(employee.getOrganization()).thenReturn(organization);
        when(organization.getId()).thenReturn(organizationId);
        profile = new EmployeePayrollProfile();
        profile.setInsuranceType(EmployeePayrollProfile.InsuranceType.STANDARD_4A);
        profile.setEmployerIncentive(EmployeePayrollProfile.EmployerIncentive.NONE);
        profile.setMealPaymentType(EmployeePayrollProfile.MealPaymentType.CASH);
        profile.setTransportPaymentType(EmployeePayrollProfile.TransportPaymentType.CASH);
        profile.setWorkedDays(30);
        rules = new PayrollLegalParameter();
        rules.setTaxYear(2026);
        rules.setMinimumWageGross(new BigDecimal("33030.00"));
        rules.setSgkDailyBaseMin(new BigDecimal("1101.00"));
        rules.setSgkDailyBaseMax(new BigDecimal("9909.00"));
        rules.setEmployeeSgkRate(new BigDecimal("14.0000"));
        rules.setEmployeeUnemploymentRate(new BigDecimal("1.0000"));
        rules.setEmployerSgkRate(new BigDecimal("21.7500"));
        rules.setEmployerUnemploymentRate(new BigDecimal("2.0000"));
        rules.setStampTaxRate(new BigDecimal("0.007590"));
        rules.setMealIncomeTaxExemptionDaily(new BigDecimal("300.00"));
        rules.setTransportIncomeTaxExemptionDaily(new BigDecimal("158.00"));
        rules.setMealSgkExemptionDaily(new BigDecimal("158.00"));
        rules.setMealSgkExemptionRate(new BigDecimal("23.6500"));
        rules.setEmployerSgkIncentiveRate(BigDecimal.ZERO);
        rules.setEmployerTwoPointIncentiveRate(new BigDecimal("2.0000"));
        rules.setEmployerManufacturingIncentiveRate(new BigDecimal("5.0000"));
        rules.setSupportEmployeeSgkRate(new BigDecimal("7.5000"));
        rules.setSupportEmployerSgkRate(new BigDecimal("24.7500"));
        when(profileRepository.findByEmployee_IdAndOrganization_Id(employeeId, organizationId))
                .thenReturn(Optional.of(profile));
        when(legalParameterRepository.findEffective(any(LocalDate.class)))
                .thenReturn(List.of(rules));
        lenient().when(taxBracketRepository.findAllByTaxYearOrderByBracketOrderAsc(2026))
                .thenReturn(brackets());
        lenient().when(snapshotRepository.sumPriorIncomeTaxBase(any(), any(), any())).thenReturn(BigDecimal.ZERO);
        lenient().when(snapshotRepository.sumPriorIncomeTaxBeforeExemption(any(), any(), any())).thenReturn(BigDecimal.ZERO);
        lenient().when(snapshotRepository.sumPriorMinimumWageIncomeTaxBase(any(), any(), any())).thenReturn(BigDecimal.ZERO);
        lenient().when(attendanceRepository.countByEmployee_IdAndEmployee_Organization_IdAndWorkDateBetweenAndCheckOutIsNotNull(any(), any(), any(), any())).thenReturn(0L);
        lenient().when(snapshotRepository.save(any(PayrollStatutorySnapshot.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void calculateAndSave_shouldProduceMinimumWageNetAndEmployerCostFor2026() {
        Payroll payroll = payroll(new BigDecimal("33030.00"));

        PayrollStatutorySnapshot snapshot = service.calculateAndSave(payroll, 30);

        assertEquals(new BigDecimal("33030.00"), snapshot.getSgkBase());
        assertEquals(new BigDecimal("4624.20"), snapshot.getEmployeeSgk());
        assertEquals(new BigDecimal("330.30"), snapshot.getEmployeeUnemployment());
        assertEquals(new BigDecimal("28075.50"), snapshot.getIncomeTaxBase());
        assertEquals(new BigDecimal("28075.50"), snapshot.getMinimumWageIncomeTaxBase());
        assertEquals(new BigDecimal("0.00"), snapshot.getIncomeTax());
        assertEquals(new BigDecimal("0.00"), snapshot.getStampTax());
        assertEquals(new BigDecimal("28075.50"), payroll.getNetSalary());
        assertEquals(new BigDecimal("7184.03"), snapshot.getEmployerSgk());
        assertEquals(new BigDecimal("660.60"), snapshot.getEmployerUnemployment());
        assertEquals(new BigDecimal("40874.63"), snapshot.getEmployerTotalCost());
    }

    @Test
    void calculateAndSave_shouldSubtractApprovedAdjustmentDeductionsFromNetPay() {
        Payroll withoutAdjustments = payroll(new BigDecimal("50000.00"));
        service.calculateAndSave(withoutAdjustments, 30);

        Payroll withAdjustments = payroll(new BigDecimal("50000.00"));
        withAdjustments.setDeduction(new BigDecimal("250.00"));
        withAdjustments.setAdjustmentDeductions(new BigDecimal("750.00"));
        service.calculateAndSave(withAdjustments, 30);

        assertEquals(new BigDecimal("1000.00"), withoutAdjustments.getNetSalary().subtract(withAdjustments.getNetSalary()));
    }

    @Test
    void calculateAndSave_shouldApplyCumulativeTaxBracketsAndEmployerIncentive() {
        profile.setEmployerIncentive(EmployeePayrollProfile.EmployerIncentive.TWO_POINT);
        when(snapshotRepository.sumPriorIncomeTaxBase(any(), any(), any())).thenReturn(new BigDecimal("180000.00"));
        when(snapshotRepository.sumPriorIncomeTaxBeforeExemption(any(), any(), any())).thenReturn(new BigDecimal("27000.00"));
        when(snapshotRepository.sumPriorMinimumWageIncomeTaxBase(any(), any(), any())).thenReturn(new BigDecimal("180000.00"));
        Payroll payroll = payroll(new BigDecimal("50000.00"));

        PayrollStatutorySnapshot snapshot = service.calculateAndSave(payroll, 30);

        assertEquals(new BigDecimal("222500.00"), snapshot.getCumulativeIncomeTaxBase());
        assertEquals(new BigDecimal("8000.00"), snapshot.getIncomeTaxBeforeExemption());
        assertEquals(new BigDecimal("5115.10"), snapshot.getMinimumWageIncomeTaxExemption());
        assertEquals(new BigDecimal("2884.90"), snapshot.getIncomeTax());
        assertEquals(new BigDecimal("1000.00"), snapshot.getEmployerIncentiveAmount());
        assertEquals(new BigDecimal("9875.00"), snapshot.getEmployerSgk());
    }


    @Test
    void calculateAndSave_shouldApplyMealAndTransportExemptionsSeparatelyForTaxAndSgk() {
        profile.setMealPaymentType(EmployeePayrollProfile.MealPaymentType.CASH);
        profile.setTransportPaymentType(EmployeePayrollProfile.TransportPaymentType.PUBLIC_TRANSPORT_CARD);
        Payroll payroll = payroll(new BigDecimal("40000.00"));
        payroll.setMealAllowance(new BigDecimal("6000.00"));
        payroll.setTransportAllowance(new BigDecimal("3000.00"));
        payroll.setGrossSalary(new BigDecimal("49000.00"));

        PayrollStatutorySnapshot snapshot = service.calculateAndSave(payroll, 20);

        assertEquals(new BigDecimal("42840.00"), snapshot.getSgkBase());
        assertEquals(new BigDecimal("33574.00"), snapshot.getIncomeTaxBase());
        assertEquals(new BigDecimal("204.78"), snapshot.getStampTax());
        assertEquals(new BigDecimal("3000.00"), snapshot.getNonCashBenefits());
        assertEquals(new BigDecimal("37140.67"), payroll.getNetSalary());
        assertEquals(20, snapshot.getWorkedDays());
    }

    @Test
    void calculateAndSave_shouldSplitAprilMealCardExemptionByTheAprilSeventeenthRuleChange() {
        profile.setMealPaymentType(EmployeePayrollProfile.MealPaymentType.MEAL_CARD);
        PayrollLegalParameter postChangeRules = new PayrollLegalParameter();
        postChangeRules.setMealSgkExemptionDaily(new BigDecimal("300.00"));
        postChangeRules.setMealSgkExemptionRate(new BigDecimal("100.0000"));
        when(legalParameterRepository.findEffective(LocalDate.of(2026, 4, 17)))
                .thenReturn(List.of(postChangeRules));
        when(attendanceRepository.countByEmployee_IdAndEmployee_Organization_IdAndWorkDateBetweenAndCheckOutIsNotNull(
                employeeId, organizationId, LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 30))).thenReturn(20L);
        when(attendanceRepository.countByEmployee_IdAndEmployee_Organization_IdAndWorkDateBetweenAndCheckOutIsNotNull(
                employeeId, organizationId, LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 16))).thenReturn(10L);
        when(attendanceRepository.countByEmployee_IdAndEmployee_Organization_IdAndWorkDateBetweenAndCheckOutIsNotNull(
                employeeId, organizationId, LocalDate.of(2026, 4, 17), LocalDate.of(2026, 4, 30))).thenReturn(10L);
        Payroll payroll = payroll(new BigDecimal("40000.00"));
        payroll.setPayrollPeriod(LocalDate.of(2026, 4, 1));
        payroll.setMealAllowance(new BigDecimal("6000.00"));
        payroll.setGrossSalary(new BigDecimal("46000.00"));

        PayrollStatutorySnapshot snapshot = service.calculateAndSave(payroll, 20);

        assertEquals(new BigDecimal("42290.50"), snapshot.getSgkBase());
        assertEquals(20, snapshot.getMealEligibleDays());
        assertEquals(10, snapshot.getMealEligibleDaysBeforeChange());
        assertEquals(10, snapshot.getMealEligibleDaysAfterChange());
    }

    @Test
    void calculateAndSave_shouldApplyTheEffectiveFullMealCardSgkExemptionRate() {
        profile.setMealPaymentType(EmployeePayrollProfile.MealPaymentType.MEAL_CARD);
        rules.setMealSgkExemptionDaily(new BigDecimal("300.00"));
        rules.setMealSgkExemptionRate(new BigDecimal("100.0000"));
        Payroll payroll = payroll(new BigDecimal("42000.00"));
        payroll.setMealAllowance(new BigDecimal("9000.00"));
        payroll.setGrossSalary(new BigDecimal("51000.00"));

        PayrollStatutorySnapshot snapshot = service.calculateAndSave(payroll, 30);

        assertEquals(new BigDecimal("42000.00"), snapshot.getSgkBase());
        assertEquals(new BigDecimal("9000.00"), snapshot.getNonCashBenefits());
    }

    @Test
    void calculateAndSave_shouldUseSocialSecuritySupportRatesForRetiredEmployees() {
        profile.setInsuranceType(EmployeePayrollProfile.InsuranceType.SOCIAL_SECURITY_SUPPORT);
        Payroll payroll = payroll(new BigDecimal("50000.00"));

        PayrollStatutorySnapshot snapshot = service.calculateAndSave(payroll, 30);

        assertEquals(new BigDecimal("3750.00"), snapshot.getEmployeeSgk());
        assertEquals(new BigDecimal("0.00"), snapshot.getEmployeeUnemployment());
        assertEquals(new BigDecimal("12375.00"), snapshot.getEmployerSgk());
        assertEquals(new BigDecimal("0.00"), snapshot.getEmployerUnemployment());
    }

    @Test
    void calculateAndSave_shouldContinueCumulativeTaxAfterEmployerChange() {
        profile.setPreviousEmployerTaxYear(2026);
        profile.setPreviousEmployerCumulativeTaxBase(new BigDecimal("100000.00"));
        profile.setPreviousEmployerTaxWithheldBeforeExemption(new BigDecimal("15000.00"));
        Payroll payroll = payroll(new BigDecimal("50000.00"));

        PayrollStatutorySnapshot snapshot = service.calculateAndSave(payroll, 30);

        assertEquals(new BigDecimal("142500.00"), snapshot.getCumulativeIncomeTaxBase());
        assertEquals(new BigDecimal("6375.00"), snapshot.getIncomeTaxBeforeExemption());
        assertEquals(new BigDecimal("2163.67"), snapshot.getIncomeTax());
    }


    @Test
    void calculateAndSave_shouldDisableMinimumWageExemptionsForSecondaryEmployer() {
        profile.setMinimumWageExemptionEnabled(false);
        Payroll payroll = payroll(new BigDecimal("50000.00"));

        PayrollStatutorySnapshot snapshot = service.calculateAndSave(payroll, 30);

        assertEquals(new BigDecimal("0.00"), snapshot.getMinimumWageIncomeTaxExemption());
        assertEquals(new BigDecimal("0.00"), snapshot.getMinimumWageStampTaxExemption());
        assertEquals(new BigDecimal("6375.00"), snapshot.getIncomeTax());
        assertEquals(new BigDecimal("379.50"), snapshot.getStampTax());
    }

    @Test
    void calculateAndSave_shouldRejectMissingYearRulesInsteadOfUsingStaleRates() {
        doReturn(List.of()).when(legalParameterRepository).findEffective(LocalDate.of(2027, 1, 1));

        Payroll nextYearPayroll = payroll(new BigDecimal("50000.00"));
        nextYearPayroll.setPayrollPeriod(LocalDate.of(2027, 1, 1));
        assertThrows(BusinessException.class, () -> service.calculateAndSave(nextYearPayroll, 30));
    }

    @Test
    void calculateAndSave_shouldRejectLegalRulesFromAnotherTaxYear() {
        rules.setTaxYear(2027);
        Payroll payroll = payroll(new BigDecimal("50000.00"));

        assertThrows(BusinessException.class, () -> service.calculateAndSave(payroll, 30));
    }

    @Test
    void calculateAndSave_shouldRejectIncompleteIncomeTaxBrackets() {
        List<PayrollTaxBracket> invalidBrackets = brackets();
        invalidBrackets.get(1).setLowerBound(new BigDecimal("191000.00"));
        when(taxBracketRepository.findAllByTaxYearOrderByBracketOrderAsc(2026)).thenReturn(invalidBrackets);
        Payroll payroll = payroll(new BigDecimal("50000.00"));

        assertThrows(BusinessException.class, () -> service.calculateAndSave(payroll, 30));
    }

    @Test
    void calculateAndSave_shouldRejectBaseSalaryBelowProratedMinimumWage() {
        Payroll payroll = payroll(new BigDecimal("30000.00"));

        assertThrows(BusinessException.class, () -> service.calculateAndSave(payroll, 30));
    }


    @Test
    void calculateAndSave_shouldReuseOriginalProfileWhenRecalculatingAnExistingPayroll() {
        EmployeePayrollProfile changedProfile = new EmployeePayrollProfile();
        changedProfile.setInsuranceType(EmployeePayrollProfile.InsuranceType.SOCIAL_SECURITY_SUPPORT);
        changedProfile.setEmployerIncentive(EmployeePayrollProfile.EmployerIncentive.NONE);
        changedProfile.setMealPaymentType(EmployeePayrollProfile.MealPaymentType.CASH);
        changedProfile.setTransportPaymentType(EmployeePayrollProfile.TransportPaymentType.CASH);
        changedProfile.setWorkedDays(30);
        PayrollStatutorySnapshot originalSnapshot = new PayrollStatutorySnapshot();
        originalSnapshot.setInsuranceType(EmployeePayrollProfile.InsuranceType.STANDARD_4A.name());
        originalSnapshot.setEmployerIncentive(EmployeePayrollProfile.EmployerIncentive.TWO_POINT.name());
        originalSnapshot.setMealPaymentType(EmployeePayrollProfile.MealPaymentType.CASH.name());
        originalSnapshot.setTransportPaymentType(EmployeePayrollProfile.TransportPaymentType.CASH.name());
        originalSnapshot.setMinimumWageExemptionEnabled(true);
        originalSnapshot.setWorkedDays(30);
        originalSnapshot.setPreviousEmployerCumulativeTaxBase(BigDecimal.ZERO);
        originalSnapshot.setPreviousEmployerTaxWithheldBeforeExemption(BigDecimal.ZERO);
        when(snapshotRepository.findByPayroll_Id(any())).thenReturn(Optional.of(originalSnapshot));
        when(profileRepository.findByEmployee_IdAndOrganization_Id(employeeId, organizationId))
                .thenReturn(Optional.of(changedProfile));
        Payroll payroll = payroll(new BigDecimal("50000.00"));

        PayrollStatutorySnapshot recalculated = service.calculateAndSave(payroll, 30);

        assertEquals(new BigDecimal("7000.00"), recalculated.getEmployeeSgk());
        assertEquals(new BigDecimal("1000.00"), recalculated.getEmployerIncentiveAmount());
    }

    private Payroll payroll(BigDecimal gross) {
        Payroll payroll = new Payroll();
        payroll.setEmployee(employee);
        payroll.setPayrollPeriod(LocalDate.of(2026, 12, 1));
        payroll.setBaseSalary(gross);
        payroll.setOvertimePayment(BigDecimal.ZERO);
        payroll.setBonus(BigDecimal.ZERO);
        payroll.setMealAllowance(BigDecimal.ZERO);
        payroll.setTransportAllowance(BigDecimal.ZERO);
        payroll.setDeduction(BigDecimal.ZERO);
        payroll.setAdjustmentEarnings(BigDecimal.ZERO);
        payroll.setAdjustmentDeductions(BigDecimal.ZERO);
        payroll.setGrossSalary(gross);
        return payroll;
    }

    private List<PayrollTaxBracket> brackets() {
        return List.of(
                bracket(1, "0.00", "190000.00", "15.0000", "0.00"),
                bracket(2, "190000.00", "400000.00", "20.0000", "28500.00"),
                bracket(3, "400000.00", "1500000.00", "27.0000", "70500.00"),
                bracket(4, "1500000.00", "5300000.00", "35.0000", "367500.00"),
                bracket(5, "5300000.00", null, "40.0000", "1697500.00")
        );
    }

    private PayrollTaxBracket bracket(int order, String lower, String upper, String rate, String baseTax) {
        PayrollTaxBracket bracket = new PayrollTaxBracket();
        bracket.setTaxYear(2026);
        bracket.setBracketOrder(order);
        bracket.setLowerBound(new BigDecimal(lower));
        bracket.setUpperBound(upper == null ? null : new BigDecimal(upper));
        bracket.setRate(new BigDecimal(rate));
        bracket.setBaseTax(new BigDecimal(baseTax));
        return bracket;
    }
}
