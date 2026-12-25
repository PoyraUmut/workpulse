package com.workpulse.attendance.repository;

import com.workpulse.attendance.entity.AttendanceCorrectionRequest;
import com.workpulse.attendance.enums.AttendanceCorrectionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface AttendanceCorrectionRepository extends JpaRepository<AttendanceCorrectionRequest, UUID> {

    @EntityGraph(attributePaths = {"attendance", "employee"})
    Page<AttendanceCorrectionRequest> findAllByOrganization_Id(UUID organizationId, Pageable pageable);


    @Query("""
            select case when count(r) > 0 then true else false end
            from AttendanceCorrectionRequest r
            where r.attendance.id = :attendanceId
              and r.status = :status
            """)
    boolean existsByAttendanceAndStatus(
            @Param("attendanceId") UUID attendanceId,
            @Param("status") AttendanceCorrectionStatus status
    );

    @Query("""
            select r
            from AttendanceCorrectionRequest r
            join fetch r.attendance
            join fetch r.employee
            where r.employee.id = :employeeId
              and r.organization.id = :organizationId
            order by r.createdAt desc
            """)
    Page<AttendanceCorrectionRequest> findAllForEmployee(
            @Param("employeeId") UUID employeeId,
            @Param("organizationId") UUID organizationId,
            Pageable pageable
    );

    @Query("""
            select r
            from AttendanceCorrectionRequest r
            join fetch r.attendance
            join fetch r.employee e
            where r.organization.id = :organizationId
              and r.status = :status
              and e.manager.id = :managerId
            order by r.createdAt asc
            """)
    Page<AttendanceCorrectionRequest> findPendingForManager(
            @Param("managerId") UUID managerId,
            @Param("organizationId") UUID organizationId,
            @Param("status") AttendanceCorrectionStatus status,
            Pageable pageable
    );

    @Query("""
            select r
            from AttendanceCorrectionRequest r
            join fetch r.attendance
            join fetch r.employee
            where r.organization.id = :organizationId
              and r.status = :status
            order by r.createdAt asc
            """)
    Page<AttendanceCorrectionRequest> findPendingForOrganization(
            @Param("organizationId") UUID organizationId,
            @Param("status") AttendanceCorrectionStatus status,
            Pageable pageable
    );

    @Query("""
            select r
            from AttendanceCorrectionRequest r
            join fetch r.attendance
            join fetch r.employee
            where r.id = :requestId
              and r.organization.id = :organizationId
            """)
    java.util.Optional<AttendanceCorrectionRequest> findByIdAndOrganization(
            @Param("requestId") UUID requestId,
            @Param("organizationId") UUID organizationId
    );
}