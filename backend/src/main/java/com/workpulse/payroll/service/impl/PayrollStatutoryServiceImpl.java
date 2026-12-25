package com.workpulse.payroll.service.impl;

import com.workpulse.common.exception.BusinessException;
import com.workpulse.attendance.repository.AttendanceRepository;
import com.workpulse.payroll.entity.EmployeePayrollProfile;
import com.workpulse.payroll.entity.Payroll;
import com.workpulse.payroll.entity.PayrollLegalParameter;
import com.workpulse.payroll.entity.PayrollStatutorySnapshot;
import com.workpulse.payroll.entity.PayrollTaxBracket;
import com.workpulse.payroll.repository.EmployeePayrollProfileRepository;
import com.workpulse.payroll.repository.PayrollLegalParameterRepository;
import com.workpulse.payroll.repository.PayrollStatutorySnapshotRepository;
import com.workpulse.payroll.repository.PayrollTaxBracketRepository;
import com.workpulse.payroll.service.PayrollStatutoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PayrollStatutoryServiceImpl implements PayrollStatutoryService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal THIRTY = new BigDecimal("30");
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private final AttendanceRepository attendanceRepository;
    private final EmployeePayrollProfileRepository profileRepository;
    private final PayrollLegalParameterRepository legalParameterRepository;
    private final PayrollTaxBracketRepository taxBracketRepository;
    private final PayrollStatutorySnapshotRepository snapshotRepository;

    @Override
    @Transactional
    public PayrollStatutorySnapshot calculateAndSave(Payroll payroll, Integer requestedWorkedDays) {
        YearMonth period = YearMonth.from(payroll.getPayrollPeriod());
        LocalDate yearStart = period.atDay(1).withDayOfYear(1);
        PayrollStatutorySnapshot snapshot = snapshotRepository.findByPayroll_Id(payroll.getId()).orElse(null);
        PayrollLegalParameter rules = snapshot != null && snapshot.getLegalParameterId() != null
                ? legalParameterRepository.findById(snapshot.getLegalParameterId())
                    .orElseThrow(() -> new BusinessException("The original legal payroll rules are unavailable."))
                : legalParameterRepository.findEffective(period.atDay(1)).stream().findFirst()
                    .orElseThrow(() -> new BusinessException("No statutory payroll rules are configured for this period."));
        if (!rules.getTaxYear().equals(period.getYear())) {
            throw new BusinessException("Statutory payroll rules do not match the payroll period year.");
        }
        List<PayrollTaxBracket> brackets = taxBracketRepository.findAllByTaxYearOrderByBracketOrderAsc(rules.getTaxYear());
        validateTaxBrackets(rules.getTaxYear(), brackets);

        EmployeePayrollProfile profile = snapshot != null && snapshot.getInsuranceType() != null
                ? profileFromSnapshot(snapshot)
                : profileRepository.findByEmployee_IdAndOrganization_Id(
                    payroll.getEmployee().getId(), payroll.getEmployee().getOrganization().getId()
                ).orElseGet(() -> createDefaultProfile(payroll));
        int workedDays = requestedWorkedDays == null ? (profile.getWorkedDays() == null ? 30 : profile.getWorkedDays()) : requestedWorkedDays;
        if (workedDays < 0 || workedDays > 30) {
            throw new BusinessException("Payroll worked days must be between 0 and 30.");
        }

        BigDecimal gross = money(payroll.getGrossSalary());
        BigDecimal minimumBaseForDays = rules.getMinimumWageGross()
                .multiply(BigDecimal.valueOf(workedDays)).divide(THIRTY, 2, RoundingMode.HALF_UP);
        if (workedDays > 0 && money(payroll.getBaseSalary()).compareTo(minimumBaseForDays) < 0) {
            throw new BusinessException("The prorated base salary cannot be below the statutory minimum wage.");
        }
        BigDecimal days = BigDecimal.valueOf(workedDays);
        BigDecimal meal = money(payroll.getMealAllowance());
        BigDecimal transport = money(payroll.getTransportAllowance());
        LocalDate periodStart = period.atDay(1);
        LocalDate periodEnd = period.atEndOfMonth();
        int attendanceWorkedDays = Math.toIntExact(attendanceRepository
                .countByEmployee_IdAndEmployee_Organization_IdAndWorkDateBetweenAndCheckOutIsNotNull(
                        payroll.getEmployee().getId(), payroll.getEmployee().getOrganization().getId(),
                        periodStart, periodEnd));
        if (attendanceWorkedDays > workedDays) {
            throw new BusinessException("Completed attendance days cannot exceed payroll paid days.");
        }
        int mealEligibleDays = attendanceWorkedDays > 0 ? attendanceWorkedDays : workedDays;
        int mealEligibleDaysBeforeChange = period.isBefore(YearMonth.of(2026, 4)) ? mealEligibleDays : 0;
        int mealEligibleDaysAfterChange = period.isAfter(YearMonth.of(2026, 4)) ? mealEligibleDays : 0;
        PayrollLegalParameter postChangeMealRules = rules;
        if (period.equals(YearMonth.of(2026, 4))) {
            postChangeMealRules = legalParameterRepository.findEffective(LocalDate.of(2026, 4, 17))
                    .stream().findFirst()
                    .orElseThrow(() -> new BusinessException("The 2026-04-17 meal SGK rule is not configured."));
            if (attendanceWorkedDays > 0) {
                mealEligibleDaysBeforeChange = Math.toIntExact(attendanceRepository
                        .countByEmployee_IdAndEmployee_Organization_IdAndWorkDateBetweenAndCheckOutIsNotNull(
                                payroll.getEmployee().getId(), payroll.getEmployee().getOrganization().getId(),
                                periodStart, LocalDate.of(2026, 4, 16)));
                mealEligibleDaysAfterChange = Math.toIntExact(attendanceRepository
                        .countByEmployee_IdAndEmployee_Organization_IdAndWorkDateBetweenAndCheckOutIsNotNull(
                                payroll.getEmployee().getId(), payroll.getEmployee().getOrganization().getId(),
                                LocalDate.of(2026, 4, 17), periodEnd));
                mealEligibleDays = mealEligibleDaysBeforeChange + mealEligibleDaysAfterChange;
            } else {
                mealEligibleDaysBeforeChange = workedDays;
                mealEligibleDaysAfterChange = 0;
            }
        }
        int transportEligibleDays = mealEligibleDays;
        if (profile.getMealPaymentType() == EmployeePayrollProfile.MealPaymentType.ON_PREMISES && meal.signum() > 0) {
            throw new BusinessException("On-premises meals are in-kind benefits and must not be entered as a cash or meal-card allowance.");
        }
        if (profile.getTransportPaymentType() == EmployeePayrollProfile.TransportPaymentType.EMPLOYER_TRANSPORT && transport.signum() > 0) {
            throw new BusinessException("Employer-provided transport is an in-kind service and must not be entered as a cash transport allowance.");
        }
        BigDecimal nonCashBenefits = BigDecimal.ZERO;
        if (profile.getMealPaymentType() == EmployeePayrollProfile.MealPaymentType.MEAL_CARD) {
            nonCashBenefits = nonCashBenefits.add(meal);
        }
        if (profile.getTransportPaymentType() == EmployeePayrollProfile.TransportPaymentType.PUBLIC_TRANSPORT_CARD) {
            nonCashBenefits = nonCashBenefits.add(transport);
        }
        BigDecimal mealIncomeExemption = mealIncomeExemption(profile, rules, meal, BigDecimal.valueOf(mealEligibleDays));
        BigDecimal transportIncomeExemption = transportIncomeExemption(profile, rules, transport, BigDecimal.valueOf(transportEligibleDays));
        BigDecimal mealSgkExemption = mealSgkExemption(profile, rules, postChangeMealRules, meal,
                mealEligibleDaysBeforeChange, mealEligibleDaysAfterChange);
        BigDecimal transportSgkExemption = transportSgkExemption(profile, transport);
        BigDecimal sgkBaseBeforeLimits = gross.subtract(mealSgkExemption).subtract(transportSgkExemption).max(BigDecimal.ZERO);
        BigDecimal sgkMinimum = rules.getSgkDailyBaseMin().multiply(days);
        BigDecimal sgkMaximum = rules.getSgkDailyBaseMax().multiply(days);
        BigDecimal sgkBase = sgkBaseBeforeLimits.max(sgkMinimum).min(sgkMaximum).setScale(2, RoundingMode.HALF_UP);

        BigDecimal employeeSgkRate = rules.getEmployeeSgkRate();
        BigDecimal employeeUnemploymentRate = rules.getEmployeeUnemploymentRate();
        if (profile.getInsuranceType() == EmployeePayrollProfile.InsuranceType.SOCIAL_SECURITY_SUPPORT) {
            employeeSgkRate = rules.getSupportEmployeeSgkRate();
            employeeUnemploymentRate = BigDecimal.ZERO;
        }
        BigDecimal employeeSgk = percent(sgkBase, employeeSgkRate);
        BigDecimal employeeUnemployment = percent(sgkBase, employeeUnemploymentRate);
        BigDecimal incomeTaxBase = gross.subtract(employeeSgk).subtract(employeeUnemployment)
                .subtract(mealIncomeExemption).subtract(transportIncomeExemption).max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal priorIncomeTaxBase = snapshotRepository.sumPriorIncomeTaxBase(
                payroll.getEmployee().getId(), yearStart, period.atDay(1));
        BigDecimal priorIncomeTaxBeforeExemption = snapshotRepository.sumPriorIncomeTaxBeforeExemption(
                payroll.getEmployee().getId(), yearStart, period.atDay(1));
        BigDecimal priorEmployerTaxBase = profile.getPreviousEmployerTaxYear() != null
                && profile.getPreviousEmployerTaxYear().equals(rules.getTaxYear())
                ? money(profile.getPreviousEmployerCumulativeTaxBase()) : BigDecimal.ZERO;
        BigDecimal priorEmployerTaxWithheld = profile.getPreviousEmployerTaxYear() != null
                && profile.getPreviousEmployerTaxYear().equals(rules.getTaxYear())
                ? money(profile.getPreviousEmployerTaxWithheldBeforeExemption()) : BigDecimal.ZERO;
        BigDecimal cumulativeBase = priorEmployerTaxBase.add(priorIncomeTaxBase).add(incomeTaxBase);
        BigDecimal taxBeforeExemption = taxFor(cumulativeBase, brackets)
                .subtract(priorIncomeTaxBeforeExemption)
                .subtract(priorEmployerTaxWithheld).max(BigDecimal.ZERO);

        BigDecimal minimumWageGross = rules.getMinimumWageGross().multiply(days).divide(THIRTY, 8, RoundingMode.HALF_UP);
        BigDecimal minimumWageTaxBase = minimumWageGross
                .subtract(percent(minimumWageGross, employeeSgkRate))
                .subtract(percent(minimumWageGross, employeeUnemploymentRate)).max(BigDecimal.ZERO);
        BigDecimal priorMinimumWageCumulativeBase = snapshotRepository.sumPriorMinimumWageIncomeTaxBase(
                payroll.getEmployee().getId(), yearStart, period.atDay(1));
        BigDecimal minimumWageTaxExemption = Boolean.FALSE.equals(profile.getMinimumWageExemptionEnabled())
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : taxFor(priorMinimumWageCumulativeBase.add(minimumWageTaxBase), brackets)
                    .subtract(taxFor(priorMinimumWageCumulativeBase, brackets)).max(BigDecimal.ZERO)
                    .min(taxBeforeExemption);
        BigDecimal incomeTax = taxBeforeExemption.subtract(minimumWageTaxExemption).max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal stampTaxBeforeExemption = percent(gross, rules.getStampTaxRate().multiply(HUNDRED));
        BigDecimal minimumWageStampExemption = Boolean.FALSE.equals(profile.getMinimumWageExemptionEnabled())
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : rules.getMinimumWageGross().multiply(days).divide(THIRTY, 8, RoundingMode.HALF_UP)
                    .multiply(rules.getStampTaxRate()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal stampTax = stampTaxBeforeExemption.subtract(minimumWageStampExemption).max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal employerSgkRate = rules.getEmployerSgkRate();
        BigDecimal incentiveRate = rules.getEmployerSgkIncentiveRate();
        if (profile.getEmployerIncentive() == EmployeePayrollProfile.EmployerIncentive.TWO_POINT) {
            incentiveRate = rules.getEmployerTwoPointIncentiveRate();
        } else if (profile.getEmployerIncentive() == EmployeePayrollProfile.EmployerIncentive.FIVE_POINT_MANUFACTURING) {
            incentiveRate = rules.getEmployerManufacturingIncentiveRate();
        } else {
            incentiveRate = BigDecimal.ZERO;
        }
        BigDecimal employerUnemploymentRate = rules.getEmployerUnemploymentRate();
        if (profile.getInsuranceType() == EmployeePayrollProfile.InsuranceType.SOCIAL_SECURITY_SUPPORT) {
            employerSgkRate = rules.getSupportEmployerSgkRate();
            employerUnemploymentRate = BigDecimal.ZERO;
            incentiveRate = BigDecimal.ZERO;
        }
        BigDecimal employerIncentiveAmount = percent(sgkBase, incentiveRate);
        BigDecimal employerSgk = percent(sgkBase, employerSgkRate.subtract(incentiveRate));
        BigDecimal employerUnemployment = percent(sgkBase, employerUnemploymentRate);
        BigDecimal manualDeduction = money(payroll.getDeduction()).add(money(payroll.getAdjustmentDeductions()));
        BigDecimal net = gross.subtract(nonCashBenefits).subtract(employeeSgk).subtract(employeeUnemployment).subtract(incomeTax)
                .subtract(stampTax).subtract(manualDeduction).setScale(2, RoundingMode.HALF_UP);
        if (net.signum() < 0) {
            throw new BusinessException("Statutory payroll deductions exceed gross earnings.");
        }
        BigDecimal employerCost = gross.add(employerSgk).add(employerUnemployment).setScale(2, RoundingMode.HALF_UP);

        payroll.setNetSalary(net);
        if (snapshot == null) {
            snapshot = new PayrollStatutorySnapshot();
        }
        snapshot.setPayroll(payroll);
        snapshot.setLegalParameterId(rules.getId());
        snapshot.setInsuranceType(profile.getInsuranceType().name());
        snapshot.setEmployerIncentive(profile.getEmployerIncentive().name());
        snapshot.setMealPaymentType(profile.getMealPaymentType().name());
        snapshot.setTransportPaymentType(profile.getTransportPaymentType().name());
        snapshot.setMinimumWageExemptionEnabled(profile.getMinimumWageExemptionEnabled());
        snapshot.setPreviousEmployerTaxYear(profile.getPreviousEmployerTaxYear());
        snapshot.setPreviousEmployerCumulativeTaxBase(money(profile.getPreviousEmployerCumulativeTaxBase()));
        snapshot.setPreviousEmployerTaxWithheldBeforeExemption(money(profile.getPreviousEmployerTaxWithheldBeforeExemption()));
        snapshot.setTaxYear(rules.getTaxYear());
        snapshot.setWorkedDays(workedDays);
        snapshot.setMealEligibleDays(mealEligibleDays);
        snapshot.setMealEligibleDaysBeforeChange(mealEligibleDaysBeforeChange);
        snapshot.setMealEligibleDaysAfterChange(mealEligibleDaysAfterChange);
        snapshot.setTransportEligibleDays(transportEligibleDays);
        snapshot.setGrossEarnings(gross);
        snapshot.setNonCashBenefits(nonCashBenefits.setScale(2, RoundingMode.HALF_UP));
        snapshot.setSgkBase(sgkBase);
        snapshot.setEmployeeSgk(employeeSgk);
        snapshot.setEmployeeUnemployment(employeeUnemployment);
        snapshot.setIncomeTaxBase(incomeTaxBase);
        snapshot.setCumulativeIncomeTaxBase(cumulativeBase);
        snapshot.setIncomeTaxBeforeExemption(taxBeforeExemption.setScale(2, RoundingMode.HALF_UP));
        snapshot.setMinimumWageIncomeTaxExemption(minimumWageTaxExemption.setScale(2, RoundingMode.HALF_UP));
        snapshot.setMinimumWageIncomeTaxBase(minimumWageTaxBase.setScale(2, RoundingMode.HALF_UP));
        snapshot.setIncomeTax(incomeTax);
        snapshot.setStampTaxBeforeExemption(stampTaxBeforeExemption);
        snapshot.setMinimumWageStampTaxExemption(minimumWageStampExemption);
        snapshot.setStampTax(stampTax);
        snapshot.setEmployerSgk(employerSgk);
        snapshot.setEmployerUnemployment(employerUnemployment);
        snapshot.setEmployerIncentiveAmount(employerIncentiveAmount);
        snapshot.setEmployerTotalCost(employerCost);
        snapshot.setCalculatedAt(LocalDateTime.now());
        payroll.setStatutorySnapshot(snapshot);
        return snapshotRepository.save(snapshot);
    }


    private EmployeePayrollProfile profileFromSnapshot(PayrollStatutorySnapshot snapshot) {
        EmployeePayrollProfile profile = new EmployeePayrollProfile();
        profile.setInsuranceType(EmployeePayrollProfile.InsuranceType.valueOf(snapshot.getInsuranceType()));
        profile.setEmployerIncentive(EmployeePayrollProfile.EmployerIncentive.valueOf(snapshot.getEmployerIncentive()));
        profile.setMealPaymentType(EmployeePayrollProfile.MealPaymentType.valueOf(snapshot.getMealPaymentType()));
        profile.setTransportPaymentType(EmployeePayrollProfile.TransportPaymentType.valueOf(snapshot.getTransportPaymentType()));
        profile.setWorkedDays(snapshot.getWorkedDays());
        profile.setMinimumWageExemptionEnabled(snapshot.getMinimumWageExemptionEnabled());
        profile.setPreviousEmployerTaxYear(snapshot.getPreviousEmployerTaxYear());
        profile.setPreviousEmployerCumulativeTaxBase(snapshot.getPreviousEmployerCumulativeTaxBase());
        profile.setPreviousEmployerTaxWithheldBeforeExemption(snapshot.getPreviousEmployerTaxWithheldBeforeExemption());
        return profile;
    }

    private EmployeePayrollProfile createDefaultProfile(Payroll payroll) {
        EmployeePayrollProfile profile = new EmployeePayrollProfile();
        profile.setEmployee(payroll.getEmployee());
        profile.setOrganization(payroll.getEmployee().getOrganization());
        profile.setInsuranceType(EmployeePayrollProfile.InsuranceType.STANDARD_4A);
        profile.setEmployerIncentive(EmployeePayrollProfile.EmployerIncentive.NONE);
        profile.setMealPaymentType(EmployeePayrollProfile.MealPaymentType.CASH);
        profile.setTransportPaymentType(EmployeePayrollProfile.TransportPaymentType.CASH);
        profile.setWorkedDays(30);
        return profileRepository.save(profile);
    }

    private BigDecimal mealIncomeExemption(EmployeePayrollProfile profile, PayrollLegalParameter rules, BigDecimal amount, BigDecimal days) {
        if (profile.getMealPaymentType() == EmployeePayrollProfile.MealPaymentType.ON_PREMISES) return amount;
        return amount.min(rules.getMealIncomeTaxExemptionDaily().multiply(days));
    }

    private BigDecimal transportIncomeExemption(EmployeePayrollProfile profile, PayrollLegalParameter rules, BigDecimal amount, BigDecimal days) {
        if (profile.getTransportPaymentType() == EmployeePayrollProfile.TransportPaymentType.CASH) return BigDecimal.ZERO;
        return amount.min(rules.getTransportIncomeTaxExemptionDaily().multiply(days));
    }

    private BigDecimal mealSgkExemption(
            EmployeePayrollProfile profile,
            PayrollLegalParameter rules,
            PayrollLegalParameter postChangeRules,
            BigDecimal amount,
            int daysBeforeChange,
            int daysAfterChange
    ) {
        if (profile.getMealPaymentType() == EmployeePayrollProfile.MealPaymentType.ON_PREMISES) return amount;
        BigDecimal beforeDays = BigDecimal.valueOf(daysBeforeChange);
        BigDecimal afterDays = BigDecimal.valueOf(daysAfterChange);
        BigDecimal totalExemptionLimit = rules.getMealSgkExemptionDaily().multiply(beforeDays)
                .add(postChangeRules.getMealSgkExemptionDaily().multiply(afterDays));
        if (profile.getMealPaymentType() == EmployeePayrollProfile.MealPaymentType.MEAL_CARD) {
            BigDecimal totalDays = beforeDays.add(afterDays);
            if (totalDays.signum() == 0) return BigDecimal.ZERO;
            BigDecimal dailyMealAmount = amount.divide(totalDays, 8, RoundingMode.HALF_UP);
            BigDecimal beforeAmount = dailyMealAmount.multiply(beforeDays);
            BigDecimal afterAmount = dailyMealAmount.multiply(afterDays);
            BigDecimal beforeExemption = beforeAmount.multiply(rules.getMealSgkExemptionRate())
                    .divide(HUNDRED, 8, RoundingMode.HALF_UP)
                    .min(rules.getMealSgkExemptionDaily().multiply(beforeDays));
            BigDecimal afterExemption = afterAmount.multiply(postChangeRules.getMealSgkExemptionRate())
                    .divide(HUNDRED, 8, RoundingMode.HALF_UP)
                    .min(postChangeRules.getMealSgkExemptionDaily().multiply(afterDays));
            return beforeExemption.add(afterExemption).setScale(2, RoundingMode.HALF_UP);
        }
        return amount.min(totalExemptionLimit).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal transportSgkExemption(EmployeePayrollProfile profile, BigDecimal amount) {
        return profile.getTransportPaymentType() == EmployeePayrollProfile.TransportPaymentType.CASH
                ? BigDecimal.ZERO : amount;
    }

    private void validateTaxBrackets(Integer taxYear, List<PayrollTaxBracket> brackets) {
        if (brackets.isEmpty()) {
            throw new BusinessException("Income tax brackets are not configured for this payroll year.");
        }

        BigDecimal expectedLowerBound = BigDecimal.ZERO;
        BigDecimal expectedBaseTax = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        for (int index = 0; index < brackets.size(); index++) {
            PayrollTaxBracket bracket = brackets.get(index);
            BigDecimal lowerBound = bracket.getLowerBound();
            BigDecimal upperBound = bracket.getUpperBound();
            BigDecimal rate = bracket.getRate();
            BigDecimal baseTax = bracket.getBaseTax();
            boolean lastBracket = index == brackets.size() - 1;

            if (!taxYear.equals(bracket.getTaxYear())
                    || bracket.getBracketOrder() != index + 1
                    || lowerBound == null
                    || lowerBound.compareTo(expectedLowerBound) != 0
                    || rate == null
                    || rate.signum() < 0
                    || rate.compareTo(HUNDRED) > 0
                    || baseTax == null
                    || baseTax.compareTo(expectedBaseTax) != 0
                    || (lastBracket && upperBound != null)
                    || (!lastBracket && (upperBound == null || upperBound.compareTo(lowerBound) <= 0))) {
                throw new BusinessException("Income tax brackets are incomplete or inconsistent for this payroll year.");
            }

            if (!lastBracket) {
                expectedBaseTax = baseTax.add(upperBound.subtract(lowerBound)
                        .multiply(rate).divide(HUNDRED, 8, RoundingMode.HALF_UP))
                        .setScale(2, RoundingMode.HALF_UP);
                expectedLowerBound = upperBound;
            }
        }
    }

    private BigDecimal taxFor(BigDecimal cumulativeBase, List<PayrollTaxBracket> brackets) {
        if (cumulativeBase.signum() <= 0) return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        PayrollTaxBracket bracket = brackets.stream()
                .filter(item -> cumulativeBase.compareTo(item.getLowerBound()) >= 0)
                .reduce((first, second) -> second)
                .orElse(brackets.getFirst());
        return bracket.getBaseTax().add(cumulativeBase.subtract(bracket.getLowerBound())
                .multiply(bracket.getRate()).divide(HUNDRED, 8, RoundingMode.HALF_UP))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal percent(BigDecimal amount, BigDecimal rate) {
        return amount.multiply(rate).divide(HUNDRED, 8, RoundingMode.HALF_UP).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal money(BigDecimal amount) {
        return amount == null ? ZERO : amount.setScale(2, RoundingMode.HALF_UP);
    }
}
