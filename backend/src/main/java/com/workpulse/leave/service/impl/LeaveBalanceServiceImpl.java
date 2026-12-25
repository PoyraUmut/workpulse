package com.workpulse.leave.service.impl;

import com.workpulse.common.exception.BusinessException;
import com.workpulse.employee.entity.Employee;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.leave.dto.response.LeaveBalanceResponse;
import com.workpulse.leave.entity.LeaveBalanceEntry;
import com.workpulse.leave.entity.LeaveRequest;
import com.workpulse.leave.enums.LeaveLedgerEntryType;
import com.workpulse.leave.enums.LeaveType;
import com.workpulse.leave.repository.LeaveBalanceEntryRepository;
import com.workpulse.leave.service.LeaveBalanceService;
import com.workpulse.organizationSettings.entity.OrganizationSettings;
import com.workpulse.organizationSettings.repository.OrganizationSettingsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LeaveBalanceServiceImpl implements LeaveBalanceService {

    private final EmployeeRepository employeeRepository;
    private final LeaveBalanceEntryRepository entryRepository;
    private final OrganizationSettingsRepository settingsRepository;

    @Override
    @Transactional
    public LeaveBalanceResponse getCurrentBalance(Employee employee) {
        employee = lockEmployee(employee);
        int year = LocalDate.now().getYear();
        ensureAllocation(employee, year);
        return buildBalance(employee, year);
    }

    @Override
    @Transactional
    public void recordUsage(LeaveRequest leave) {
        Employee employee = lockEmployee(leave.getEmployee());
        if (leave.getLeaveType() != LeaveType.ANNUAL) {
            return;
        }

        int year = leave.getStartDate().getYear();
        if (leave.getEndDate().getYear() != year) {
            throw new BusinessException("Annual leave requests must be within one calendar year.");
        }

        ensureAllocation(employee, year);
        LeaveBalanceResponse balance = buildBalance(employee, year);
        if (balance.remainingDays() < leave.getTotalDays()) {
            throw new BusinessException("Insufficient annual leave balance. Remaining days: " + balance.remainingDays());
        }

        if (!entryRepository.existsByLeaveRequest_IdAndEntryTypeAndLeaveYear(
                leave.getId(), LeaveLedgerEntryType.USAGE, year)) {
            saveEntry(leave, year, LeaveLedgerEntryType.USAGE, -leave.getTotalDays(),
                    "Annual leave approved and deducted.");
        }
    }

    @Override
    @Transactional
    public void reverseUsage(LeaveRequest leave) {
        lockEmployee(leave.getEmployee());
        if (leave.getLeaveType() != LeaveType.ANNUAL) {
            return;
        }

        int year = leave.getStartDate().getYear();
        if (!entryRepository.existsByLeaveRequest_IdAndEntryTypeAndLeaveYear(
                leave.getId(), LeaveLedgerEntryType.USAGE, year)) {
            return;
        }
        if (!entryRepository.existsByLeaveRequest_IdAndEntryTypeAndLeaveYear(
                leave.getId(), LeaveLedgerEntryType.REVERSAL, year)) {
            saveEntry(leave, year, LeaveLedgerEntryType.REVERSAL, leave.getTotalDays(),
                    "Annual leave cancellation restored the balance.");
        }
    }

    @Override
    @Transactional
    public LeaveBalanceResponse adjustBalance(Employee employee, int daysDelta, String reason) {
        employee = lockEmployee(employee);
        if (daysDelta == 0) {
            throw new BusinessException("A balance adjustment must change the balance by at least one day.");
        }
        int year = LocalDate.now().getYear();
        ensureAllocation(employee, year);
        LeaveBalanceResponse balance = buildBalance(employee, year);
        if (balance.remainingDays() + daysDelta < 0) {
            throw new BusinessException("The adjustment cannot reduce the annual leave balance below zero.");
        }

        LeaveBalanceEntry entry = new LeaveBalanceEntry();
        entry.setOrganization(employee.getOrganization());
        entry.setEmployee(employee);
        entry.setLeaveYear(year);
        entry.setEntryType(LeaveLedgerEntryType.ADJUSTMENT);
        entry.setDaysDelta(daysDelta);
        entry.setDescription(reason);
        entryRepository.save(entry);
        return buildBalance(employee, year);
    }

    private Employee lockEmployee(Employee employee) {
        return employeeRepository.findByIdAndOrganizationIdForUpdate(
                employee.getId(), employee.getOrganization().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found."));
    }

    private void ensureAllocation(Employee employee, int year) {
        if (entryRepository.existsByEmployee_IdAndLeaveYearAndEntryTypeAndLeaveRequestIsNull(
                employee.getId(), year, LeaveLedgerEntryType.ALLOCATION)) {
            return;
        }

        OrganizationSettings settings = settingsRepository
                .findByOrganizationId(employee.getOrganization().getId())
                .orElseThrow(() -> new BusinessException("Organization leave settings are missing."));

        LeaveBalanceEntry allocation = new LeaveBalanceEntry();
        allocation.setOrganization(employee.getOrganization());
        allocation.setEmployee(employee);
        allocation.setLeaveYear(year);
        allocation.setEntryType(LeaveLedgerEntryType.ALLOCATION);
        if (settings.getAnnualLeaveDays() > 0) {
            allocation.setDaysDelta(settings.getAnnualLeaveDays());
            allocation.setDescription("Annual entitlement based on organization leave settings.");
            entryRepository.save(allocation);
        }

        if (Boolean.TRUE.equals(settings.getCarryOverLeave()) && year > employee.getHireDate().getYear()) {
            int previousBalance = entryRepository
                    .findAllByEmployee_IdAndLeaveYearAndOrganization_Id(employee.getId(), year - 1,
                            employee.getOrganization().getId())
                    .stream()
                    .mapToInt(LeaveBalanceEntry::getDaysDelta)
                    .sum();
            int carryOver = Math.min(Math.max(previousBalance, 0), settings.getMaxCarryOverDays());
            if (carryOver > 0 && !entryRepository.existsByEmployee_IdAndLeaveYearAndEntryTypeAndLeaveRequestIsNull(
                    employee.getId(), year, LeaveLedgerEntryType.CARRY_OVER)) {
                LeaveBalanceEntry entry = new LeaveBalanceEntry();
                entry.setOrganization(employee.getOrganization());
                entry.setEmployee(employee);
                entry.setLeaveYear(year);
                entry.setEntryType(LeaveLedgerEntryType.CARRY_OVER);
                entry.setDaysDelta(carryOver);
                entry.setDescription("Unused balance carried over from " + (year - 1) + ".");
                entryRepository.save(entry);
            }
        }
    }

    private LeaveBalanceResponse buildBalance(Employee employee, int year) {
        List<LeaveBalanceEntry> entries = entryRepository.findAllByEmployee_IdAndLeaveYearAndOrganization_Id(
                employee.getId(), year, employee.getOrganization().getId());
        int entitlement = sum(entries, LeaveLedgerEntryType.ALLOCATION);
        int carryOver = sum(entries, LeaveLedgerEntryType.CARRY_OVER);
        int adjustments = sum(entries, LeaveLedgerEntryType.ADJUSTMENT);
        int used = -Math.min(0, sum(entries, LeaveLedgerEntryType.USAGE));
        int reversals = sum(entries, LeaveLedgerEntryType.REVERSAL);
        int netUsed = Math.max(0, used - reversals);
        return new LeaveBalanceResponse(employee.getId(), employee.getFullName(), year,
                entitlement, carryOver, adjustments, netUsed,
                entitlement + carryOver + adjustments - netUsed);
    }

    private int sum(List<LeaveBalanceEntry> entries, LeaveLedgerEntryType type) {
        return entries.stream().filter(entry -> entry.getEntryType() == type)
                .mapToInt(LeaveBalanceEntry::getDaysDelta).sum();
    }

    private void saveEntry(LeaveRequest leave, int year, LeaveLedgerEntryType type, int days, String description) {
        LeaveBalanceEntry entry = new LeaveBalanceEntry();
        entry.setOrganization(leave.getEmployee().getOrganization());
        entry.setEmployee(leave.getEmployee());
        entry.setLeaveYear(year);
        entry.setEntryType(type);
        entry.setDaysDelta(days);
        entry.setLeaveRequest(leave);
        entry.setDescription(description);
        entryRepository.save(entry);
    }
}
