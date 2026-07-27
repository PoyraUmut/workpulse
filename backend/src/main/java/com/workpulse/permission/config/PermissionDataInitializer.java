package com.workpulse.permission.config;

import com.workpulse.permission.PermissionConstants;
import com.workpulse.permission.entity.Permission;
import com.workpulse.permission.repository.PermissionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class PermissionDataInitializer implements CommandLineRunner {

    private final PermissionRepository permissionRepository;

    @Override
    public void run(String... args) {

        Map<String, String> permissions = Map.ofEntries(

                Map.entry(PermissionConstants.EMPLOYEE_READ, "View employees"),
                Map.entry(PermissionConstants.EMPLOYEE_CREATE, "Create employees"),
                Map.entry(PermissionConstants.EMPLOYEE_UPDATE, "Update employees"),
                Map.entry(PermissionConstants.EMPLOYEE_DELETE, "Delete employees"),

                Map.entry(PermissionConstants.DEPARTMENT_READ, "View departments"),
                Map.entry(PermissionConstants.DEPARTMENT_CREATE, "Create departments"),
                Map.entry(PermissionConstants.DEPARTMENT_UPDATE, "Update departments"),
                Map.entry(PermissionConstants.DEPARTMENT_DELETE, "Delete departments"),

                Map.entry(PermissionConstants.LEAVE_READ, "View leave requests"),
                Map.entry(PermissionConstants.LEAVE_CREATE, "Create leave requests"),
                Map.entry(PermissionConstants.LEAVE_APPROVE, "Approve leave requests"),

                Map.entry(PermissionConstants.DOCUMENT_READ, "View documents"),
                Map.entry(PermissionConstants.DOCUMENT_UPLOAD, "Upload documents"),
                Map.entry(PermissionConstants.DOCUMENT_DELETE, "Delete documents"),

                Map.entry(PermissionConstants.PAYROLL_READ, "View payroll"),
                Map.entry(PermissionConstants.PAYROLL_UPDATE, "Update payroll"),

                Map.entry(PermissionConstants.REPORT_VIEW, "View reports"),

                Map.entry(PermissionConstants.NOTIFICATION_SEND, "Send notifications")
        );

        permissions.forEach(this::createPermissionIfNotExists);
    }

    private void createPermissionIfNotExists(String name, String description) {

        if (permissionRepository.existsByName(name)) {
            return;
        }

        Permission permission = new Permission();
        permission.setName(name);
        permission.setDescription(description);

        permissionRepository.save(permission);
    }
}