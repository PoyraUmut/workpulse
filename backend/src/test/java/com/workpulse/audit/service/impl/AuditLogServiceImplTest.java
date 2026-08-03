package com.workpulse.audit.service.impl;

import com.workpulse.audit.dto.response.AuditLogResponse;
import com.workpulse.audit.entity.AuditLog;
import com.workpulse.audit.enums.AuditAction;
import com.workpulse.audit.enums.AuditModule;
import com.workpulse.audit.repository.AuditLogRepository;
import com.workpulse.auth.entity.User;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.common.security.TenantInfo;
import com.workpulse.common.security.TenantService;
import com.workpulse.organization.entity.Organization;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditLogServiceImplTest {
 @Mock TenantService tenantService; @Mock AuditLogRepository auditLogRepository; @InjectMocks AuditLogServiceImpl auditLogService;
 @Test void log_shouldSaveAuditLogForCurrentTenant(){UUID orgId=UUID.randomUUID(),userId=UUID.randomUUID(),entityId=UUID.randomUUID(); Organization org=mock(Organization.class); TenantInfo tenant=new TenantInfo(userId,orgId,null,"user@test.com"); ArgumentCaptor<AuditLog> captor=ArgumentCaptor.forClass(AuditLog.class); when(tenantService.getCurrentUser()).thenReturn(tenant); when(tenantService.getCurrentOrganization()).thenReturn(org);
  auditLogService.log(AuditModule.EMPLOYEE,AuditAction.CREATE,entityId,"created");
  verify(auditLogRepository).save(captor.capture()); AuditLog log=captor.getValue(); assertEquals(org,log.getOrganization()); assertEquals(userId,log.getUserId()); assertEquals("user@test.com",log.getUserEmail()); assertEquals(AuditModule.EMPLOYEE,log.getModule()); assertEquals(AuditAction.CREATE,log.getAction()); assertEquals(entityId,log.getEntityId()); assertEquals("created",log.getDescription()); }
 @Test void log_shouldSaveAuditLogForExplicitUser(){UUID userId=UUID.randomUUID(),entityId=UUID.randomUUID(); Organization org=mock(Organization.class); User user=mock(User.class); when(user.getId()).thenReturn(userId); when(user.getEmail()).thenReturn("user@test.com"); ArgumentCaptor<AuditLog> captor=ArgumentCaptor.forClass(AuditLog.class);
  auditLogService.log(org,user,AuditModule.AUTH,AuditAction.LOGIN,entityId,"logged in");
  verify(auditLogRepository).save(captor.capture()); assertEquals(org,captor.getValue().getOrganization()); assertEquals(userId,captor.getValue().getUserId()); assertEquals("user@test.com",captor.getValue().getUserEmail()); }
 @Test void findAll_shouldReturnMappedLogsForCurrentOrganization(){UUID orgId=UUID.randomUUID(); Pageable pageable=PageRequest.of(0,10); AuditLog log=log(UUID.randomUUID()); when(tenantService.getOrganizationId()).thenReturn(orgId); when(auditLogRepository.findAllByOrganizationId(orgId,pageable)).thenReturn(new PageImpl<>(List.of(log),pageable,1));
  Page<AuditLogResponse> page=auditLogService.findAll(pageable);
  assertEquals(1,page.getTotalElements()); verify(auditLogRepository).findAllByOrganizationId(orgId,pageable); }
 @Test void findById_shouldReturnMappedLog_whenLogExists(){UUID orgId=UUID.randomUUID(),logId=UUID.randomUUID(); AuditLog log=log(logId); when(tenantService.getOrganizationId()).thenReturn(orgId); when(auditLogRepository.findByIdAndOrganizationId(logId,orgId)).thenReturn(Optional.of(log));
  assertEquals(logId,auditLogService.findById(logId).id()); verify(auditLogRepository).findByIdAndOrganizationId(logId,orgId); }
 @Test void findById_shouldThrowResourceNotFoundException_whenLogDoesNotExist(){UUID orgId=UUID.randomUUID(),logId=UUID.randomUUID(); when(tenantService.getOrganizationId()).thenReturn(orgId); when(auditLogRepository.findByIdAndOrganizationId(logId,orgId)).thenReturn(Optional.empty()); ResourceNotFoundException exception=assertThrows(ResourceNotFoundException.class,()->auditLogService.findById(logId)); assertEquals("Audit log not found.",exception.getMessage()); }
 private AuditLog log(UUID id){AuditLog log=mock(AuditLog.class); lenient().when(log.getId()).thenReturn(id); lenient().when(log.getUserId()).thenReturn(UUID.randomUUID()); lenient().when(log.getUserEmail()).thenReturn("user@test.com"); lenient().when(log.getModule()).thenReturn(AuditModule.EMPLOYEE); lenient().when(log.getAction()).thenReturn(AuditAction.CREATE); lenient().when(log.getEntityId()).thenReturn(UUID.randomUUID()); lenient().when(log.getDescription()).thenReturn("created"); lenient().when(log.getIpAddress()).thenReturn(null); return log;}
}
