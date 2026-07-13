package com.workpulse.auth.service.impl;

import com.workpulse.auth.dto.request.RegisterRequest;
import com.workpulse.auth.dto.response.RegisterResponse;
import com.workpulse.auth.entity.User;
import com.workpulse.auth.mapper.UserMapper;
import com.workpulse.auth.repository.UserRepository;
import com.workpulse.auth.service.AuthService;
import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.organization.entity.Organization;
import com.workpulse.organization.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public RegisterResponse register(RegisterRequest request) {

        log.info("Registering user with email: {}", request.email());

        if (userRepository.existsByEmail(request.email())) {

            log.warn(
                    "Registration failed. Email already exists: {}",
                    request.email()
            );

            throw new BusinessException("Email already exists.");
        }

        Organization organization = organizationRepository.findById(request.organizationId())
                .orElseThrow(() -> {

                    log.warn(
                            "Organization not found. Id: {}",
                            request.organizationId()
                    );

                    return new ResourceNotFoundException("Organization not found.");
                });

        User user = UserMapper.toEntity(
                request,
                organization
        );

        user.setPassword(
                passwordEncoder.encode(request.password())
        );

        User savedUser = userRepository.save(user);

        log.info(
                "User registered successfully. Id: {}",
                savedUser.getId()
        );

        return UserMapper.toResponse(savedUser);
    }

}