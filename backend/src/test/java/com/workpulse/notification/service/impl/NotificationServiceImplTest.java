package com.workpulse.notification.service.impl;

import com.workpulse.auth.entity.User;
import com.workpulse.auth.repository.UserRepository;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.common.security.TenantService;
import com.workpulse.notification.dto.request.CreateNotificationRequest;
import com.workpulse.notification.dto.response.NotificationResponse;
import com.workpulse.notification.entity.Notification;
import com.workpulse.notification.enums.NotificationType;
import com.workpulse.notification.repository.NotificationRepository;
import com.workpulse.organization.entity.Organization;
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
class NotificationServiceImplTest {
 @Mock NotificationRepository notificationRepository; @Mock UserRepository userRepository; @Mock TenantService tenantService; @InjectMocks NotificationServiceImpl notificationService;
 @Test void create_shouldSaveAndReturnResponse_whenUserExists(){UUID orgId=UUID.randomUUID(),userId=UUID.randomUUID(),notificationId=UUID.randomUUID(); CreateNotificationRequest request=new CreateNotificationRequest("Title","Message",NotificationType.GENERAL,userId); User user=user(userId); Organization org=mock(Organization.class); Notification saved=notification(notificationId,user,false); when(tenantService.getOrganizationId()).thenReturn(orgId); when(userRepository.findByIdAndOrganization_Id(userId,orgId)).thenReturn(Optional.of(user)); when(tenantService.getCurrentOrganization()).thenReturn(org); when(notificationRepository.save(any(Notification.class))).thenReturn(saved);
  NotificationResponse response=notificationService.create(request);
  assertEquals(notificationId,response.id()); assertEquals("Title",response.title()); verify(notificationRepository).save(any(Notification.class)); }
 @Test void create_shouldThrowResourceNotFoundException_whenUserMissing(){UUID orgId=UUID.randomUUID(),userId=UUID.randomUUID(); when(tenantService.getOrganizationId()).thenReturn(orgId); when(userRepository.findByIdAndOrganization_Id(userId,orgId)).thenReturn(Optional.empty()); assertThrows(ResourceNotFoundException.class,()->notificationService.create(new CreateNotificationRequest("Title","Message",NotificationType.GENERAL,userId))); verifyNoInteractions(notificationRepository); }
 @Test void findAll_shouldReturnCurrentUserNotifications(){UUID userId=UUID.randomUUID(); Pageable pageable=PageRequest.of(0,10); Notification notification=notification(UUID.randomUUID(),user(userId),false); when(tenantService.getUserId()).thenReturn(userId); when(notificationRepository.findAllByUser_IdOrderByCreatedAtDesc(userId,pageable)).thenReturn(new PageImpl<>(List.of(notification),pageable,1)); Page<NotificationResponse> page=notificationService.findAll(pageable); assertEquals(1,page.getTotalElements()); verify(notificationRepository).findAllByUser_IdOrderByCreatedAtDesc(userId,pageable); }
 @Test void findById_shouldReturnResponse_whenNotificationExists(){UUID userId=UUID.randomUUID(),id=UUID.randomUUID(); Notification notification=notification(id,user(userId),false); when(tenantService.getUserId()).thenReturn(userId); when(notificationRepository.findByIdAndUser_Id(id,userId)).thenReturn(Optional.of(notification)); assertEquals(id,notificationService.findById(id).id()); }
 @Test void findById_shouldThrowResourceNotFoundException_whenNotificationMissing(){UUID userId=UUID.randomUUID(),id=UUID.randomUUID(); when(tenantService.getUserId()).thenReturn(userId); when(notificationRepository.findByIdAndUser_Id(id,userId)).thenReturn(Optional.empty()); assertThrows(ResourceNotFoundException.class,()->notificationService.findById(id)); }
 @Test void markAsRead_shouldSaveNotification_whenNotificationIsUnread(){UUID userId=UUID.randomUUID(),id=UUID.randomUUID(); Notification notification=notification(id,user(userId),false); when(tenantService.getUserId()).thenReturn(userId); when(notificationRepository.findByIdAndUser_Id(id,userId)).thenReturn(Optional.of(notification)); NotificationResponse response=notificationService.markAsRead(id); assertEquals(id,response.id()); verify(notification).setIsRead(true); verify(notification).setReadAt(any()); verify(notificationRepository).save(notification); }
 @Test void markAsRead_shouldNotSave_whenNotificationIsAlreadyRead(){UUID userId=UUID.randomUUID(),id=UUID.randomUUID(); Notification notification=notification(id,user(userId),true); when(tenantService.getUserId()).thenReturn(userId); when(notificationRepository.findByIdAndUser_Id(id,userId)).thenReturn(Optional.of(notification)); notificationService.markAsRead(id); verify(notificationRepository,never()).save(any()); }
 @Test void delete_shouldDeleteNotification_whenFound(){UUID userId=UUID.randomUUID(),id=UUID.randomUUID(); Notification notification=notification(id,user(userId),false); when(tenantService.getUserId()).thenReturn(userId); when(notificationRepository.findByIdAndUser_Id(id,userId)).thenReturn(Optional.of(notification)); notificationService.delete(id); verify(notificationRepository).delete(notification); }
 @Test void delete_shouldThrowResourceNotFoundException_whenMissing(){UUID userId=UUID.randomUUID(),id=UUID.randomUUID(); when(tenantService.getUserId()).thenReturn(userId); when(notificationRepository.findByIdAndUser_Id(id,userId)).thenReturn(Optional.empty()); assertThrows(ResourceNotFoundException.class,()->notificationService.delete(id)); verify(notificationRepository,never()).delete(any()); }
 @Test void getUnreadCount_shouldReturnRepositoryCount(){UUID userId=UUID.randomUUID(); when(tenantService.getUserId()).thenReturn(userId); when(notificationRepository.countByUser_IdAndIsReadFalse(userId)).thenReturn(4L); assertEquals(4L,notificationService.getUnreadCount()); verify(notificationRepository).countByUser_IdAndIsReadFalse(userId); }
 private User user(UUID id){User user=mock(User.class); lenient().when(user.getId()).thenReturn(id); return user;} private Notification notification(UUID id,User user,boolean read){Notification n=mock(Notification.class); lenient().when(n.getId()).thenReturn(id); lenient().when(n.getTitle()).thenReturn("Title"); lenient().when(n.getMessage()).thenReturn("Message"); lenient().when(n.getType()).thenReturn(NotificationType.GENERAL); lenient().when(n.getIsRead()).thenReturn(read); lenient().when(n.getReadAt()).thenReturn(null); lenient().when(n.getUser()).thenReturn(user); return n;}
}
