package com.workpulse.attendance.service.impl;

import com.workpulse.attendance.dto.request.CheckInRequest;
import com.workpulse.attendance.dto.request.CheckOutRequest;
import com.workpulse.attendance.dto.response.AttendanceResponse;
import com.workpulse.attendance.entity.Attendance;
import com.workpulse.attendance.mapper.AttendanceMapper;
import com.workpulse.attendance.repository.AttendanceRepository;
import com.workpulse.attendance.service.AttendanceService;
import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.employee.entity.Employee;
import com.workpulse.employee.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class AttendanceServiceImpl implements AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final EmployeeRepository employeeRepository;

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'MANAGER')")
    public AttendanceResponse checkIn(CheckInRequest request) {

        log.info("Employee check-in requested. Employee Id: {}", request.employeeId());

        Employee employee = getEmployeeById(request.employeeId());

        if (attendanceRepository.existsByEmployeeAndWorkDate(employee, LocalDate.now())) {

            log.warn(
                    "Check-in failed. Employee already checked in today. Employee Id: {}",
                    employee.getId()
            );

            throw new BusinessException("Employee has already checked in today.");
        }

        Attendance attendance = AttendanceMapper.toEntity(employee);

        Attendance savedAttendance = attendanceRepository.save(attendance);

        log.info(
                "Check-in completed successfully. Attendance Id: {}",
                savedAttendance.getId()
        );

        return AttendanceMapper.toResponse(savedAttendance);
    }

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'MANAGER')")
    public AttendanceResponse checkOut(CheckOutRequest request) {

        log.info("Employee check-out requested. Employee Id: {}", request.employeeId());

        Employee employee = getEmployeeById(request.employeeId());

        Attendance attendance = attendanceRepository
                .findByEmployeeAndWorkDate(employee, LocalDate.now())
                .orElseThrow(() -> {

                    log.warn(
                            "Attendance not found for today. Employee Id: {}",
                            employee.getId()
                    );

                    return new ResourceNotFoundException(
                            "Attendance record not found for today."
                    );
                });

        if (attendance.getCheckOut() != null) {

            log.warn(
                    "Check-out failed. Employee already checked out. Employee Id: {}",
                    employee.getId()
            );

            throw new BusinessException(
                    "Employee has already checked out today."
            );
        }

        attendance.setCheckOut(LocalDateTime.now());

        long workingMinutes = Duration.between(
                attendance.getCheckIn(),
                attendance.getCheckOut()
        ).toMinutes();

        attendance.setWorkingMinutes((int) workingMinutes);

        attendance.setOvertimeMinutes(
                Math.max(0, (int) workingMinutes - 480)
        );

        Attendance updatedAttendance = attendanceRepository.save(attendance);

        log.info(
                "Check-out completed successfully. Attendance Id: {}",
                updatedAttendance.getId()
        );

        return AttendanceMapper.toResponse(updatedAttendance);
    }

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'MANAGER')")
    public Page<AttendanceResponse> findAll(Pageable pageable) {

        log.info(
                "Fetching attendance records. Page: {}, Size: {}",
                pageable.getPageNumber(),
                pageable.getPageSize()
        );

        return attendanceRepository.findAll(pageable)
                .map(AttendanceMapper::toResponse);
    }



    private Employee getEmployeeById(java.util.UUID id) {

        return employeeRepository.findById(id)
                .orElseThrow(() -> {

                    log.warn("Employee not found. Id: {}", id);

                    return new ResourceNotFoundException("Employee not found.");
                });
    }

}