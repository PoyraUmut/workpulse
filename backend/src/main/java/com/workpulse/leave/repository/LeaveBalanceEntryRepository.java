package com.workpulse.leave.repository;

import com.workpulse.leave.entity.LeaveBalanceEntry;
import com.workpulse.leave.enums.LeaveLedgerEntryType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface LeaveBalanceEntryRepository extends JpaRepository<LeaveBalanceEntry, UUID> {

    List<LeaveBalanceEntry> findAllByEmployee_IdAndLeaveYearAndOrganization_Id(UUID employeeId, Integer leaveYear, UUID organizationId);

    boolean existsByEmployee_IdAndLeaveYearAndEntryTypeAndLeaveRequestIsNull(UUID employeeId, Integer leaveYear, LeaveLedgerEntryType entryType);

    boolean existsByLeaveRequest_IdAndEntryTypeAndLeaveYear(UUID leaveRequestId, LeaveLedgerEntryType entryType, Integer leaveYear);
}
