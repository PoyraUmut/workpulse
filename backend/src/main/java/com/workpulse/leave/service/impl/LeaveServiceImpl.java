package com.workpulse.leave.service.impl;

import com.workpulse.common.exception.BusinessException;
import com.workpulse.employee.entity.Employee;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.leave.dto.request.CreateLeaveRequest;
import com.workpulse.leave.dto.response.LeaveResponse;
import com.workpulse.leave.entity.LeaveRequest;
import com.workpulse.leave.enums.LeaveStatus;
import com.workpulse.leave.mapper.LeaveMapper;
import com.workpulse.leave.repository.LeaveRepository;
import com.workpulse.leave.service.LeaveService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class LeaveServiceImpl implements LeaveService {

    private final LeaveRepository leaveRepository;
    private final EmployeeRepository employeeRepository;

    @Override
    @Transactional
    public LeaveResponse create(CreateLeaveRequest request) {

        log.info("Creating leave request for employee: {}", request.employeeId());

        if (request.endDate().isBefore(request.startDate())) {
            throw new IllegalArgumentException(
                    "End date cannot be before start date."
            );
        }

        boolean hasOverlappingLeave =
                leaveRepository.existsByEmployeeIdAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        request.employeeId(),
                        request.endDate(),
                        request.startDate()
                );

        if (hasOverlappingLeave) {
            throw new BusinessException(
                    "Employee already has a leave request for the selected dates."
            );
        }

        Employee employee = getEmployeeById(request.employeeId());

        LeaveRequest leave = LeaveMapper.toEntity(request, employee);

        LeaveRequest savedLeave = leaveRepository.save(leave);

        log.info("Leave request created successfully. Id: {}", savedLeave.getId());

        return LeaveMapper.toResponse(savedLeave);
    }

    @Override
    @Transactional
    public Page<LeaveResponse> findAll(Pageable pageable) {

        return leaveRepository.findAll(pageable)
                .map(LeaveMapper::toResponse);
    }

    @Override
    @Transactional
    public LeaveResponse findById(UUID id) {

        LeaveRequest leave = getLeaveById(id);

        return LeaveMapper.toResponse(leave);
    }

    @Override
    @Transactional
    public LeaveResponse approve(UUID id) {

        LeaveRequest leave = getLeaveById(id);

        if (leave.getStatus() != LeaveStatus.PENDING) {
            throw new BusinessException(
                    "Only pending leave requests can be approved."
            );
        }

        leave.setStatus(LeaveStatus.APPROVED);

        LeaveRequest updatedLeave = leaveRepository.save(leave);

        log.info("Leave request approved: {}", updatedLeave.getId());

        return LeaveMapper.toResponse(updatedLeave);
    }

    @Override
    @Transactional
    public LeaveResponse reject(UUID id) {

        LeaveRequest leave = getLeaveById(id);

        if (leave.getStatus() != LeaveStatus.PENDING) {
            throw new BusinessException(
                    "Only pending leave requests can be rejected."
            );
        }

        leave.setStatus(LeaveStatus.REJECTED);

        LeaveRequest updatedLeave = leaveRepository.save(leave);

        log.info("Leave request rejected: {}", updatedLeave.getId());

        return LeaveMapper.toResponse(updatedLeave);
    }

    private Employee getEmployeeById(UUID employeeId) {

        return employeeRepository.findById(employeeId)
                .orElseThrow(() ->
                        new EntityNotFoundException("Employee not found."));
    }

    private LeaveRequest getLeaveById(UUID id) {

        return leaveRepository.findById(id)
                .orElseThrow(() ->
                        new EntityNotFoundException("Leave request not found."));
    }

}