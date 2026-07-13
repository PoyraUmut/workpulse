package com.workpulse.employee.service.impl;
import com.workpulse.employee.dto.request.UpdateEmployeeRequest;
import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.department.entity.Department;
import com.workpulse.department.repository.DepartmentRepository;
import com.workpulse.employee.dto.request.CreateEmployeeRequest;
import com.workpulse.employee.dto.response.EmployeeResponse;
import com.workpulse.employee.entity.Employee;
import com.workpulse.employee.mapper.EmployeeMapper;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.employee.service.EmployeeService;
import com.workpulse.organization.entity.Organization;
import com.workpulse.organization.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmployeeServiceImpl implements EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final OrganizationRepository organizationRepository;
    private final DepartmentRepository departmentRepository;

    @Override
    public EmployeeResponse create(CreateEmployeeRequest request) {

        log.info("Creating employee with email: {}", request.email());

        if (employeeRepository.existsByEmail(request.email())) {

            log.warn("Employee creation failed. Email already exists: {}", request.email());

            throw new BusinessException("Employee email already exists.");
        }

        Organization organization = organizationRepository.findById(request.organizationId())
                .orElseThrow(() -> {

                    log.warn("Organization not found. Id: {}", request.organizationId());

                    return new ResourceNotFoundException("Organization not found.");
                });

        Department department = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> {

                    log.warn("Department not found. Id: {}", request.departmentId());

                    return new ResourceNotFoundException("Department not found.");
                });

        Employee employee = EmployeeMapper.toEntity(
                request,
                organization,
                department
        );

        Employee savedEmployee = employeeRepository.save(employee);

        log.info("Employee created successfully. Id: {}", savedEmployee.getId());

        return EmployeeMapper.toResponse(savedEmployee);
    }

    @Override
    public Page<EmployeeResponse> findAll(Pageable pageable) {

        log.info(
                "Fetching employees. Page: {}, Size: {}",
                pageable.getPageNumber(),
                pageable.getPageSize()
        );

        return employeeRepository.findAll(pageable)
                .map(EmployeeMapper::toResponse);
    }

    @Override
    public EmployeeResponse findById(UUID id) {

        log.info("Fetching employee. Id: {}", id);

        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> {

                    log.warn("Employee not found. Id: {}", id);

                    return new ResourceNotFoundException("Employee not found.");
                });

        return EmployeeMapper.toResponse(employee);
    }

    @Override
    public EmployeeResponse update(UUID id, UpdateEmployeeRequest request) {

        log.info("Updating employee. Id: {}", id);

        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> {

                    log.warn("Employee not found. Id: {}", id);

                    return new ResourceNotFoundException("Employee not found.");
                });

        if (employeeRepository.existsByEmailAndIdNot(request.email(), id)) {

            log.warn(
                    "Employee update failed. Email already exists: {}",
                    request.email()
            );

            throw new BusinessException("Employee email already exists.");
        }

        employee.setFirstName(request.firstName());
        employee.setLastName(request.lastName());
        employee.setEmail(request.email());
        employee.setPhone(request.phone());
        employee.setJobTitle(request.jobTitle());
        employee.setHireDate(request.hireDate());
        employee.setSalary(request.salary());

        Employee updatedEmployee = employeeRepository.save(employee);

        log.info("Employee updated successfully. Id: {}", id);

        return EmployeeMapper.toResponse(updatedEmployee);
    }
    @Override
    public void delete(UUID id) {

        log.info("Deleting employee. Id: {}", id);

        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> {

                    log.warn("Employee not found. Id: {}", id);

                    return new ResourceNotFoundException("Employee not found.");
                });

        employeeRepository.delete(employee);

        log.info("Employee deleted successfully. Id: {}", id);
    }


}