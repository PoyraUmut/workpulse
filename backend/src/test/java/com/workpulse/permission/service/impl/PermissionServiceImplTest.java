package com.workpulse.permission.service.impl;

import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.permission.dto.request.CreatePermissionRequest;
import com.workpulse.permission.dto.request.UpdatePermissionRequest;
import com.workpulse.permission.dto.response.PermissionResponse;
import com.workpulse.permission.entity.Permission;
import com.workpulse.permission.repository.PermissionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PermissionServiceImplTest {
 @Mock PermissionRepository permissionRepository; @InjectMocks PermissionServiceImpl permissionService;
 @Test void create_shouldSaveAndReturnResponse_whenNameIsAvailable(){UUID id=UUID.randomUUID(); CreatePermissionRequest r=createRequest(); Permission saved=permission(id,r.getName(),r.getDescription()); when(permissionRepository.existsByName(r.getName())).thenReturn(false); when(permissionRepository.save(any(Permission.class))).thenReturn(saved); PermissionResponse response=permissionService.create(r); assertEquals(id,response.id()); assertEquals(r.getName(),response.name()); verify(permissionRepository).save(any(Permission.class)); }
 @Test void create_shouldThrowBusinessException_whenNameExists(){CreatePermissionRequest r=createRequest(); when(permissionRepository.existsByName(r.getName())).thenReturn(true); BusinessException e=assertThrows(BusinessException.class,()->permissionService.create(r)); assertEquals("Permission already exists.",e.getMessage()); verify(permissionRepository,never()).save(any()); }
 @Test void findAll_shouldReturnMappedPage(){Pageable p=PageRequest.of(0,10); Permission permission=permission(UUID.randomUUID(),"EMPLOYEE_READ","Read"); when(permissionRepository.findAll(p)).thenReturn(new PageImpl<>(List.of(permission),p,1)); Page<PermissionResponse> page=permissionService.findAll(p); assertEquals(1,page.getTotalElements()); verify(permissionRepository).findAll(p); }
 @Test void findById_shouldReturnResponse_whenFound(){UUID id=UUID.randomUUID(); Permission permission=permission(id,"EMPLOYEE_READ","Read"); when(permissionRepository.findById(id)).thenReturn(Optional.of(permission)); assertEquals(id,permissionService.findById(id).id()); }
 @Test void findById_shouldThrowResourceNotFoundException_whenMissing(){UUID id=UUID.randomUUID(); when(permissionRepository.findById(id)).thenReturn(Optional.empty()); assertThrows(ResourceNotFoundException.class,()->permissionService.findById(id)); }
 @Test void update_shouldSaveDescriptionAndReturnResponse_whenFound(){UUID id=UUID.randomUUID(); Permission existing=mock(Permission.class); Permission updated=permission(id,"EMPLOYEE_READ","Updated"); UpdatePermissionRequest r=updateRequest(); when(permissionRepository.findById(id)).thenReturn(Optional.of(existing)); when(permissionRepository.save(existing)).thenReturn(updated); assertEquals("Updated",permissionService.update(id,r).description()); verify(existing).setDescription(r.getDescription()); verify(permissionRepository).save(existing); }
 @Test void update_shouldThrowResourceNotFoundException_whenMissing(){UUID id=UUID.randomUUID(); when(permissionRepository.findById(id)).thenReturn(Optional.empty()); assertThrows(ResourceNotFoundException.class,()->permissionService.update(id,updateRequest())); verify(permissionRepository,never()).save(any()); }
 @Test void delete_shouldDeletePermission_whenFound(){UUID id=UUID.randomUUID(); Permission permission=permission(id,"EMPLOYEE_READ","Read"); when(permissionRepository.findById(id)).thenReturn(Optional.of(permission)); permissionService.delete(id); verify(permissionRepository).delete(permission); }
 @Test void delete_shouldThrowResourceNotFoundException_whenMissing(){UUID id=UUID.randomUUID(); when(permissionRepository.findById(id)).thenReturn(Optional.empty()); assertThrows(ResourceNotFoundException.class,()->permissionService.delete(id)); verify(permissionRepository,never()).delete(any()); }
 private CreatePermissionRequest createRequest(){CreatePermissionRequest r=new CreatePermissionRequest(); r.setName("EMPLOYEE_READ"); r.setDescription("Read"); return r;} private UpdatePermissionRequest updateRequest(){UpdatePermissionRequest r=new UpdatePermissionRequest(); r.setDescription("Updated"); return r;} private Permission permission(UUID id,String name,String description){Permission p=mock(Permission.class); lenient().when(p.getId()).thenReturn(id); lenient().when(p.getName()).thenReturn(name); lenient().when(p.getDescription()).thenReturn(description); return p;}
}
