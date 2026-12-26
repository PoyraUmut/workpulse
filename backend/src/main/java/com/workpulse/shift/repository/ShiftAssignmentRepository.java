package com.workpulse.shift.repository;

import com.workpulse.shift.entity.ShiftAssignment;
import com.workpulse.employee.enums.EmployeeStatus;
import com.workpulse.leave.enums.LeaveStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

public interface ShiftAssignmentRepository extends JpaRepository<ShiftAssignment, UUID> {

    long countByOrganization_IdAndActiveTrue(UUID organizationId);

    long countByOrganization_IdAndActiveTrueAndStartAtGreaterThan(
            UUID organizationId, LocalDateTime startAt
    );

    long countByOrganization_IdAndActiveTrueAndEndAtLessThanEqual(
            UUID organizationId, LocalDateTime endAt
    );

    long countByOrganization_IdAndActiveTrueAndStartAtLessThanEqualAndEndAtGreaterThan(
            UUID organizationId, LocalDateTime startAt, LocalDateTime endAt
    );


    @Query("""
            select count(distinct a.employee.id)
            from ShiftAssignment a
            where a.organization.id = :organizationId
              and a.active = true
              and a.employee.status = :employeeStatus
              and a.startAt < :dayEnd
              and a.endAt >= :dayStart
              and not exists (
                  select leaveRequest.id
                  from LeaveRequest leaveRequest
                  where leaveRequest.employee.id = a.employee.id
                    and leaveRequest.status = :leaveStatus
                    and leaveRequest.startDate <= :workDate
                    and leaveRequest.endDate >= :workDate
              )
            """)
    long countExpectedEmployees(
            @Param("organizationId") UUID organizationId,
            @Param("employeeStatus") EmployeeStatus employeeStatus,
            @Param("dayStart") LocalDateTime dayStart,
            @Param("dayEnd") LocalDateTime dayEnd,
            @Param("leaveStatus") LeaveStatus leaveStatus,
            @Param("workDate") java.time.LocalDate workDate
    );


    @Query("""
            select a
            from ShiftAssignment a
            join fetch a.employee
            join fetch a.shift
            where a.organization.id = :organizationId
              and a.active = true
              and a.startAt < :rangeEnd
              and a.endAt > :rangeStart
            order by a.startAt asc, a.employee.lastName asc
            """)
    java.util.List<ShiftAssignment> findCalendarForOrganization(
            @Param("organizationId") UUID organizationId,
            @Param("rangeStart") LocalDateTime rangeStart,
            @Param("rangeEnd") LocalDateTime rangeEnd
    );

    @Query("""
            select a
            from ShiftAssignment a
            join fetch a.employee
            join fetch a.shift
            where a.employee.id = :employeeId
              and a.organization.id = :organizationId
              and a.active = true
              and a.startAt < :rangeEnd
              and a.endAt > :rangeStart
            order by a.startAt asc
            """)
    java.util.List<ShiftAssignment> findCalendarForEmployee(
            @Param("employeeId") UUID employeeId,
            @Param("organizationId") UUID organizationId,
            @Param("rangeStart") LocalDateTime rangeStart,
            @Param("rangeEnd") LocalDateTime rangeEnd
    );

    @Query("""
            select a
            from ShiftAssignment a
            join fetch a.employee e
            join fetch a.shift
            where e.manager.id = :managerId
              and a.organization.id = :organizationId
              and a.active = true
              and a.startAt < :rangeEnd
              and a.endAt > :rangeStart
            order by a.startAt asc, e.lastName asc
            """)
    java.util.List<ShiftAssignment> findCalendarForManagerTeam(
            @Param("managerId") UUID managerId,
            @Param("organizationId") UUID organizationId,
            @Param("rangeStart") LocalDateTime rangeStart,
            @Param("rangeEnd") LocalDateTime rangeEnd
    );

    @Query("""
            select a
            from ShiftAssignment a
            join fetch a.employee
            where a.organization.id = :organizationId
              and a.active = true
              and a.startAt < :rangeEnd
              and a.endAt > :rangeStart
            """)
    java.util.List<ShiftAssignment> findActiveAssignmentsInRange(
            @Param("organizationId") UUID organizationId,
            @Param("rangeStart") LocalDateTime rangeStart,
            @Param("rangeEnd") LocalDateTime rangeEnd
    );

    @EntityGraph(attributePaths = {"employee", "shift"})
    Page<ShiftAssignment> findAllByOrganization_Id(UUID organizationId, Pageable pageable);


    Optional<ShiftAssignment> findByIdAndOrganization_Id(UUID id, UUID organizationId);

    @Query("""
            select case when count(a) > 0 then true else false end
            from ShiftAssignment a
            where a.id <> :assignmentId
              and a.employee.id = :employeeId
              and a.organization.id = :organizationId
              and a.active = true
              and a.startAt < :endAt
              and a.endAt > :startAt
            """)
    boolean existsOverlappingAssignmentExcludingId(
            @Param("assignmentId") UUID assignmentId,
            @Param("employeeId") UUID employeeId,
            @Param("organizationId") UUID organizationId,
            @Param("startAt") LocalDateTime startAt,
            @Param("endAt") LocalDateTime endAt
    );

    @Query("""
            select a
            from ShiftAssignment a
            where a.employee.id = :employeeId
              and a.organization.id = :organizationId
              and a.active = true
              and a.startAt <= :checkIn
              and a.endAt >= :checkIn
            order by a.startAt desc
            """)
    Optional<ShiftAssignment> findMatchingAssignment(
            @Param("employeeId") UUID employeeId,
            @Param("organizationId") UUID organizationId,
            @Param("checkIn") LocalDateTime checkIn
    );

    @Query("""
            select case when count(a) > 0 then true else false end
            from ShiftAssignment a
            where a.employee.id = :employeeId
              and a.organization.id = :organizationId
              and a.active = true
              and a.startAt < :endAt
              and a.endAt > :startAt
            """)
    boolean existsOverlappingAssignment(
            @Param("employeeId") UUID employeeId,
            @Param("organizationId") UUID organizationId,
            @Param("startAt") LocalDateTime startAt,
            @Param("endAt") LocalDateTime endAt
    );

    @Query("""
            select a
            from ShiftAssignment a
            where a.employee.id = :employeeId
              and a.organization.id = :organizationId
              and a.active = true
              and a.startAt > :checkIn
              and a.startAt <= :latestStart
            order by a.startAt asc
            """)
    Optional<ShiftAssignment> findUpcomingAssignment(
            @Param("employeeId") UUID employeeId,
            @Param("organizationId") UUID organizationId,
            @Param("checkIn") LocalDateTime checkIn,
            @Param("latestStart") LocalDateTime latestStart
    );

    @Query("""
            select a
            from ShiftAssignment a
            join fetch a.employee
            join fetch a.shift
            where a.employee.id = :employeeId
              and a.organization.id = :organizationId
              and a.active = true
            """)
    Page<ShiftAssignment> findAllForEmployee(
            @Param("employeeId") UUID employeeId,
            @Param("organizationId") UUID organizationId,
            Pageable pageable
    );

    @Query("""
            select a
            from ShiftAssignment a
            join fetch a.employee e
            join fetch a.shift
            where e.manager.id = :managerId
              and a.organization.id = :organizationId
              and a.active = true
            """)
    Page<ShiftAssignment> findAllForManagerTeam(
            @Param("managerId") UUID managerId,
            @Param("organizationId") UUID organizationId,
            Pageable pageable
    );

    @Query("""
            select a
            from ShiftAssignment a
            join fetch a.employee
            join fetch a.shift
            where a.organization.id = :organizationId
              and a.active = true
            """)
    Page<ShiftAssignment> findAllForOrganization(
            @Param("organizationId") UUID organizationId,
            Pageable pageable
    );
}