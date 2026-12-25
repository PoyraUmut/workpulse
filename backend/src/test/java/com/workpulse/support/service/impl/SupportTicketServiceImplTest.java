package com.workpulse.support.service.impl;

import com.workpulse.auth.entity.User;
import com.workpulse.auth.enums.UserRole;
import com.workpulse.auth.repository.UserRepository;
import com.workpulse.notification.entity.Notification;
import com.workpulse.notification.enums.NotificationType;
import com.workpulse.notification.repository.NotificationRepository;
import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.common.security.TenantInfo;
import com.workpulse.common.security.TenantService;
import com.workpulse.organization.entity.Organization;
import com.workpulse.organization.repository.OrganizationRepository;
import com.workpulse.support.dto.request.CreateSupportTicketMessageRequest;
import com.workpulse.support.dto.request.CreateSupportTicketRequest;
import com.workpulse.support.entity.SupportTicket;
import com.workpulse.support.entity.SupportTicketMessage;
import com.workpulse.support.enums.SupportTicketCategory;
import com.workpulse.support.enums.SupportTicketPriority;
import com.workpulse.support.enums.SupportTicketStatus;
import com.workpulse.support.repository.SupportTicketMessageRepository;
import com.workpulse.support.repository.SupportTicketRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SupportTicketServiceImplTest {

    @Mock
    private TenantService tenantService;

    @Mock
    private OrganizationRepository organizationRepository;

    @Mock
    private SupportTicketRepository ticketRepository;

    @Mock
    private SupportTicketMessageRepository messageRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private NotificationRepository notificationRepository;

    @InjectMocks
    private SupportTicketServiceImpl supportTicketService;

    private UUID userId;
    private UUID organizationId;
    private Organization organization;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        organizationId = UUID.randomUUID();
        organization = new Organization();
        organization.setName("WorkPulse Test");
    }

    @Test
    void createStoresTicketAndInitialMessageWithinCurrentOrganization() {
        when(tenantService.getCurrentUser()).thenReturn(
                new TenantInfo(userId, organizationId, UserRole.ADMIN, "admin@workpulse.test")
        );
        when(organizationRepository.findById(organizationId)).thenReturn(Optional.of(organization));
        when(ticketRepository.save(any(SupportTicket.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(messageRepository.save(any(SupportTicketMessage.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = supportTicketService.create(new CreateSupportTicketRequest(
                "  Login issue  ",
                SupportTicketCategory.BUG,
                SupportTicketPriority.HIGH,
                "  Users cannot sign in.  "
        ));

        assertEquals("WorkPulse Test", response.organizationName());
        assertEquals("Login issue", response.subject());
        assertEquals(SupportTicketStatus.OPEN, response.status());
        verify(ticketRepository).save(any(SupportTicket.class));
        verify(messageRepository).save(any(SupportTicketMessage.class));
    }

    @Test
    void platformReplyCreatesSupportNotificationForTicketCreator() {
        UUID ticketId = UUID.randomUUID();
        UUID creatorId = UUID.randomUUID();
        User creator = new User();
        Organization ticketOrganization = mock(Organization.class);
        when(ticketOrganization.getId()).thenReturn(organizationId);
        SupportTicket ticket = new SupportTicket();
        ticket.setOrganization(ticketOrganization);
        ticket.setCreatedByUserId(creatorId);
        ticket.setSubject("Login issue");
        ticket.setStatus(SupportTicketStatus.OPEN);
        when(tenantService.getCurrentUser()).thenReturn(
                new TenantInfo(UUID.randomUUID(), UUID.randomUUID(), UserRole.SUPER_ADMIN, "support@workpulse.test")
        );
        when(ticketRepository.findById(ticketId)).thenReturn(Optional.of(ticket));
        when(messageRepository.save(any(SupportTicketMessage.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(userRepository.findByIdAndOrganization_Id(creatorId, organizationId)).thenReturn(Optional.of(creator));

        supportTicketService.replyAsPlatform(ticketId, new CreateSupportTicketMessageRequest("We fixed the issue."));

        var notificationCaptor = org.mockito.ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(notificationCaptor.capture());
        assertEquals(NotificationType.SUPPORT, notificationCaptor.getValue().getType());
        assertEquals(creator, notificationCaptor.getValue().getUser());
        assertEquals(ticketOrganization, notificationCaptor.getValue().getOrganization());
        assertEquals("Login issue: We fixed the issue.", notificationCaptor.getValue().getMessage());
    }

    @Test
    void organizationCannotReadTicketOwnedByAnotherOrganization() {
        when(tenantService.getCurrentUser()).thenReturn(
                new TenantInfo(userId, organizationId, UserRole.ADMIN, "admin@workpulse.test")
        );
        when(ticketRepository.findByIdAndOrganization_Id(any(UUID.class), org.mockito.ArgumentMatchers.eq(organizationId)))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> supportTicketService.findMineById(UUID.randomUUID()));
    }

    @Test
    void organizationCannotReplyToClosedTicket() {
        UUID ticketId = UUID.randomUUID();
        SupportTicket ticket = new SupportTicket();
        ticket.setStatus(SupportTicketStatus.CLOSED);
        when(tenantService.getCurrentUser()).thenReturn(
                new TenantInfo(userId, organizationId, UserRole.ADMIN, "admin@workpulse.test")
        );
        when(ticketRepository.findByIdAndOrganization_Id(ticketId, organizationId)).thenReturn(Optional.of(ticket));

        assertThrows(
                BusinessException.class,
                () -> supportTicketService.replyAsOrganization(
                        ticketId,
                        new CreateSupportTicketMessageRequest("Follow-up")
                )
        );
        verify(messageRepository, never()).save(any(SupportTicketMessage.class));
    }

    @Test
    void organizationRoleCannotAccessPlatformQueue() {
        when(tenantService.getCurrentUser()).thenReturn(
                new TenantInfo(userId, organizationId, UserRole.ADMIN, "admin@workpulse.test")
        );

        assertThrows(
                AccessDeniedException.class,
                () -> supportTicketService.findAllForPlatform(Pageable.unpaged())
        );
        verify(ticketRepository, never()).findAllByOrderByUpdatedAtDesc(any(Pageable.class));
    }
}
