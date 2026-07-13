package com.workpulse.auth.mapper;

import com.workpulse.auth.dto.request.RegisterRequest;
import com.workpulse.auth.dto.response.RegisterResponse;
import com.workpulse.auth.entity.User;
import com.workpulse.auth.enums.UserRole;
import com.workpulse.organization.entity.Organization;

public class UserMapper {

    private UserMapper() {
    }

    public static User toEntity(
            RegisterRequest request,
            Organization organization
    ) {

        User user = new User();

        user.setEmail(request.email());
        user.setPassword(request.password());
        user.setRole(UserRole.ADMIN);
        user.setEnabled(true);
        user.setOrganization(organization);

        return user;
    }

    public static RegisterResponse toResponse(User user) {

        return new RegisterResponse(
                user.getId(),
                user.getEmail(),
                user.getRole(),
                user.getEnabled(),
                user.getOrganization().getId(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }

}