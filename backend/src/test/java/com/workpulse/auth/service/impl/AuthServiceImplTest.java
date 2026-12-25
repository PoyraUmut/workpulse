package com.workpulse.auth.service.impl;

import com.workpulse.audit.enums.AuditAction;
import com.workpulse.audit.enums.AuditModule;
import com.workpulse.audit.service.AuditLogService;
import com.workpulse.auth.dto.request.LoginRequest;
import com.workpulse.auth.dto.response.LoginResponse;
import com.workpulse.auth.entity.User;
import com.workpulse.auth.enums.UserRole;
import com.workpulse.auth.repository.UserRepository;
import com.workpulse.auth.service.RefreshTokenService;
import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.organization.entity.Organization;
import com.workpulse.security.jwt.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {
 @Mock JwtService jwtService; @Mock UserRepository userRepository; @Mock AuthenticationManager authenticationManager; @Mock AuditLogService auditLogService; @Mock RefreshTokenService refreshTokenService; @InjectMocks AuthServiceImpl authService;
 @Test void login_shouldAuditGenerateTokenAndReturnResponse_whenCredentialsAreValid(){UUID orgId=UUID.randomUUID(),userId=UUID.randomUUID(); LoginRequest request=new LoginRequest("admin@test.com","raw"); Organization org=mock(Organization.class); User user=user(userId,org,request.email()); when(userRepository.findByEmail(request.email())).thenReturn(Optional.of(user)); when(jwtService.generateToken(user)).thenReturn("token"); when(refreshTokenService.issue(user)).thenReturn("refresh-token");
  LoginResponse response=authService.login(request);
  assertEquals("token",response.accessToken()); assertEquals("Bearer",response.tokenType()); assertEquals("refresh-token",response.refreshToken()); verify(refreshTokenService).issue(user); verify(auditLogService).log(org,user,AuditModule.AUTH,AuditAction.LOGIN,userId,"User logged in: " + request.email()); verify(jwtService).generateToken(user); }
 @Test void refresh_shouldRotateRefreshTokenAndReturnNewAccessToken(){UUID userId=UUID.randomUUID(); Organization org=mock(Organization.class); User user=user(userId,org,"admin@test.com"); when(refreshTokenService.rotate("old-refresh")).thenReturn(new RefreshTokenService.Rotation(user,"new-refresh")); when(jwtService.generateToken(user)).thenReturn("new-access");
  LoginResponse response=authService.refresh("old-refresh");
  assertEquals("new-access",response.accessToken()); assertEquals("new-refresh",response.refreshToken()); verify(refreshTokenService).rotate("old-refresh"); }
 @Test void login_shouldThrowBusinessException_whenCredentialsAreInvalid(){LoginRequest request=new LoginRequest("admin@test.com","raw"); doThrow(new BadCredentialsException("invalid")).when(authenticationManager).authenticate(any()); BusinessException exception=assertThrows(BusinessException.class,()->authService.login(request)); assertEquals("Invalid email or password.",exception.getMessage()); verifyNoInteractions(userRepository,auditLogService,jwtService); }
 @Test void login_shouldThrowResourceNotFoundException_whenUserDoesNotExist(){LoginRequest request=new LoginRequest("admin@test.com","raw"); when(userRepository.findByEmail(request.email())).thenReturn(Optional.empty()); ResourceNotFoundException exception=assertThrows(ResourceNotFoundException.class,()->authService.login(request)); assertEquals("User not found.",exception.getMessage()); verifyNoInteractions(auditLogService,jwtService); }
 private User user(UUID id,Organization org,String email){User user=mock(User.class); when(user.getId()).thenReturn(id); when(user.getOrganization()).thenReturn(org); when(user.getEmail()).thenReturn(email); lenient().when(user.getRole()).thenReturn(UserRole.ADMIN); lenient().when(user.getEnabled()).thenReturn(true); return user;}
}
