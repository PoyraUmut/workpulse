package com.workpulse.employee.service;

import com.workpulse.employee.dto.request.CreateEmployeeRequest;
import com.workpulse.employee.dto.request.UpdateEmployeeRequest;
import com.workpulse.employee.dto.response.EmployeeResponse;
import com.workpulse.employee.dto.response.ManagerTeamMemberResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface EmployeeService {

    EmployeeResponse create(CreateEmployeeRequest request);

    Page<EmployeeResponse> findAll(Pageable pageable);

    Page<ManagerTeamMemberResponse> findMyTeam(Pageable pageable);

    EmployeeResponse findById(UUID id);

    EmployeeResponse update(UUID id, UpdateEmployeeRequest request);

    void offboard(UUID id);

    void delete(UUID id);
}