package com.workpulse.auth.service.impl;

import com.workpulse.audit.enums.AuditAction;
import com.workpulse.audit.enums.AuditModule;
import com.workpulse.audit.service.AuditLogService;
import com.workpulse.auth.dto.request.LoginRequest;
import com.workpulse.auth.dto.request.RegisterRequest;
import com.workpulse.auth.dto.response.LoginResponse;
import com.workpulse.auth.dto.response.RegisterResponse;
import com.workpulse.auth.entity.User;
import com.workpulse.auth.enums.UserRole;
import com.workpulse.auth.repository.UserRepository;
import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.organization.entity.Organization;
import com.workpulse.organization.repository.OrganizationRepository;
import com.workpulse.security.jwt.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {
 @Mock JwtService jwtService; @Mock UserRepository userRepository; @Mock OrganizationRepository organizationRepository; @Mock PasswordEncoder passwordEncoder; @Mock AuthenticationManager authenticationManager; @Mock AuditLogService auditLogService; @InjectMocks AuthServiceImpl authService;
 @Test void register_shouldEncodeSaveAndReturnResponse_whenRequestIsValid(){UUID orgId=UUID.randomUUID(),userId=UUID.randomUUID(); RegisterRequest request=new RegisterRequest("admin@test.com","raw",orgId); Organization org=mock(Organization.class); User saved=user(userId,org,"admin@test.com"); ArgumentCaptor<User> captor=ArgumentCaptor.forClass(User.class); when(org.getId()).thenReturn(orgId); when(userRepository.existsByEmail(request.email())).thenReturn(false); when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org)); when(passwordEncoder.encode(request.password())).thenReturn("encoded"); when(userRepository.save(any(User.class))).thenReturn(saved);
  RegisterResponse response=authService.register(request);
  assertEquals(userId,response.id()); assertEquals(request.email(),response.email()); verify(userRepository).save(captor.capture()); assertEquals("encoded",captor.getValue().getPassword()); verifyNoInteractions(authenticationManager,auditLogService,jwtService); }
 @Test void register_shouldThrowBusinessException_whenEmailExists(){RegisterRequest request=new RegisterRequest("admin@test.com","raw",UUID.randomUUID()); when(userRepository.existsByEmail(request.email())).thenReturn(true); BusinessException exception=assertThrows(BusinessException.class,()->authService.register(request)); assertEquals("Email already exists.",exception.getMessage()); verifyNoInteractions(organizationRepository,passwordEncoder,authenticationManager,auditLogService,jwtService); }
 @Test void register_shouldThrowResourceNotFoundException_whenOrganizationMissing(){UUID orgId=UUID.randomUUID(); RegisterRequest request=new RegisterRequest("admin@test.com","raw",orgId); when(userRepository.existsByEmail(request.email())).thenReturn(false); when(organizationRepository.findById(orgId)).thenReturn(Optional.empty()); assertThrows(ResourceNotFoundException.class,()->authService.register(request)); verify(userRepository,never()).save(any()); verifyNoInteractions(passwordEncoder,authenticationManager,auditLogService,jwtService); }
 @Test void login_shouldAuditGenerateTokenAndReturnResponse_whenCredentialsAreValid(){UUID orgId=UUID.randomUUID(),userId=UUID.randomUUID(); LoginRequest request=new LoginRequest("admin@test.com","raw"); Organization org=mock(Organization.class); User user=user(userId,org,request.email()); when(userRepository.findByEmail(request.email())).thenReturn(Optional.of(user)); when(jwtService.generateToken(user)).thenReturn("token");
  LoginResponse response=authService.login(request);
  assertEquals("token",response.accessToken()); assertEquals("Bearer",response.tokenType()); verify(auditLogService).log(org,user,AuditModule.AUTH,AuditAction.LOGIN,userId,"User logged in: " + request.email()); verify(jwtService).generateToken(user); }
 @Test void login_shouldThrowBusinessException_whenCredentialsAreInvalid(){LoginRequest request=new LoginRequest("admin@test.com","raw"); doThrow(new BadCredentialsException("invalid")).when(authenticationManager).authenticate(any()); BusinessException exception=assertThrows(BusinessException.class,()->authService.login(request)); assertEquals("Invalid email or password.",exception.getMessage()); verifyNoInteractions(userRepository,auditLogService,jwtService); }
 @Test void login_shouldThrowResourceNotFoundException_whenUserDoesNotExist(){LoginRequest request=new LoginRequest("admin@test.com","raw"); when(userRepository.findByEmail(request.email())).thenReturn(Optional.empty()); ResourceNotFoundException exception=assertThrows(ResourceNotFoundException.class,()->authService.login(request)); assertEquals("User not found.",exception.getMessage()); verifyNoInteractions(auditLogService,jwtService); }
 private User user(UUID id,Organization org,String email){User user=mock(User.class); when(user.getId()).thenReturn(id); when(user.getOrganization()).thenReturn(org); when(user.getEmail()).thenReturn(email); lenient().when(user.getRole()).thenReturn(UserRole.ADMIN); lenient().when(user.getEnabled()).thenReturn(true); return user;}
}
