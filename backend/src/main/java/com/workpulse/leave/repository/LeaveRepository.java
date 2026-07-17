package com.workpulse.leave.repository;

import com.workpulse.leave.entity.LeaveRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import com.workpulse.leave.enums.LeaveStatus;
import java.time.LocalDate;
import java.util.UUID;

public interface LeaveRepository extends JpaRepository<LeaveRequest, UUID> {

    @EntityGraph(attributePaths = "employee")
    @Override
    Page<LeaveRequest> findAll(Pageable pageable);

    boolean existsByEmployeeIdAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            UUID employeeId,
            LocalDate endDate,
            LocalDate startDate
    );

    long countByStatus(LeaveStatus status);
}
