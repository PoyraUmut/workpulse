package com.workpulse.department.mapper;

import com.workpulse.department.dto.request.CreateDepartmentRequest;
import com.workpulse.department.dto.response.DepartmentResponse;
import com.workpulse.department.entity.Department;
import com.workpulse.department.enums.DepartmentStatus;
import com.workpulse.organization.entity.Organization;

public class DepartmentMapper {

    private DepartmentMapper() {
    }

    public static Department toEntity(
            CreateDepartmentRequest request,
            Organization organization
    ) {

        Department department = new Department();

        department.setName(request.name());
        department.setDescription(request.description());
        department.setStatus(DepartmentStatus.ACTIVE);
        department.setOrganization(organization);

        return department;
    }

    public static DepartmentResponse toResponse(Department department) {

        return new DepartmentResponse(
                department.getId(),
                department.getName(),
                department.getDescription(),
                department.getStatus(),
                department.getOrganization().getId(),
                department.getCreatedAt(),
                department.getUpdatedAt()
        );
    }

}