package com.workpulse.employee.mapper;

import com.workpulse.employee.dto.request.CreateEmployeeRequest;
import com.workpulse.branch.entity.Branch;
import com.workpulse.employee.dto.response.EmployeeResponse;
import com.workpulse.employee.entity.Employee;
import com.workpulse.employee.enums.EmployeeStatus;
import com.workpulse.employee.enums.EmployeeWorkMode;
import com.workpulse.department.entity.Department;
import com.workpulse.organization.entity.Organization;

public class EmployeeMapper {

    private EmployeeMapper() {
    }

    public static Employee toEntity(
            CreateEmployeeRequest request,
            Organization organization,
            Department department,
            Branch branch
    ) {

        Employee employee = new Employee();

        employee.setFirstName(request.firstName());
        employee.setLastName(request.lastName());
        employee.setEmail(request.email());
        employee.setPhone(request.phone());
        employee.setJobTitle(request.jobTitle());
        employee.setHireDate(request.hireDate());
        employee.setSalary(request.salary());
        employee.setWorkMode(request.workMode() == null ? EmployeeWorkMode.SHIFT : request.workMode());

        employee.setStatus(EmployeeStatus.ACTIVE);

        employee.setOrganization(organization);
        employee.setDepartment(department);
        employee.setBranch(branch);

        return employee;
    }

    public static EmployeeResponse toResponse(Employee employee) {

        return new EmployeeResponse(
                employee.getId(),
                employee.getFirstName(),
                employee.getLastName(),
                employee.getEmail(),
                employee.getPhone(),
                employee.getJobTitle(),
                employee.getHireDate(),
                employee.getSalary(),
                employee.getStatus(),
                employee.getOrganization().getId(),
                employee.getDepartment().getId(),
                employee.getBranch().getId(),
                employee.getManager() == null ? null : employee.getManager().getId(),
                employee.getIsManager(),
                employee.getCreatedAt(),
                employee.getUpdatedAt(),
                employee.getWorkMode()
        );
    }

}