package com.workpulse.support.service.impl;

import com.workpulse.auth.enums.UserRole;
import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.common.security.TenantInfo;
import com.workpulse.common.security.TenantService;
import com.workpulse.organization.entity.Organization;
import com.workpulse.organization.repository.OrganizationRepository;
import com.workpulse.support.dto.request.CreateSupportTicketMessageRequest;
import com.workpulse.support.dto.request.CreateSupportTicketRequest;
import com.workpulse.support.dto.request.UpdateSupportTicketStatusRequest;
import com.workpulse.support.dto.response.SupportTicketMessageResponse;
import com.workpulse.support.dto.response.SupportTicketResponse;
import com.workpulse.support.entity.SupportTicket;
import com.workpulse.support.entity.SupportTicketMessage;
import com.workpulse.support.enums.SupportTicketStatus;
import com.workpulse.support.repository.SupportTicketMessageRepository;
import com.workpulse.support.repository.SupportTicketRepository;
import com.workpulse.support.service.SupportTicketService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class SupportTicketServiceImpl implements SupportTicketService {

    private final TenantService tenantService;
    private final OrganizationRepository organizationRepository;
    private final SupportTicketRepository ticketRepository;
    private final SupportTicketMessageRepository messageRepository;

    @Override
    public SupportTicketResponse create(CreateSupportTicketRequest request) {
        TenantInfo sender = requireRole(UserRole.ADMIN);
        Organization organization = organizationRepository.findById(sender.organizationId())
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found."));

        SupportTicket ticket = new SupportTicket();
        ticket.setOrganization(organization);
        ticket.setSubject(request.subject().trim());
        ticket.setCategory(request.category());
        ticket.setPriority(request.priority());
        ticket.setStatus(SupportTicketStatus.OPEN);
        ticket.setCreatedByUserId(sender.userId());
        ticket.setCreatedByEmail(sender.email());
        SupportTicket savedTicket = ticketRepository.save(ticket);

        saveMessage(savedTicket, sender, request.message());
        return toResponse(savedTicket);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<SupportTicketResponse> findMine(Pageable pageable) {
        TenantInfo sender = requireRole(UserRole.ADMIN);
        return ticketRepository.findAllByOrganization_IdOrderByUpdatedAtDesc(sender.organizationId(), pageable)
                .map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public SupportTicketResponse findMineById(UUID ticketId) {
        TenantInfo sender = requireRole(UserRole.ADMIN);
        return toResponse(findForOrganization(ticketId, sender.organizationId()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SupportTicketMessageResponse> findMineMessages(UUID ticketId) {
        TenantInfo sender = requireRole(UserRole.ADMIN);
        SupportTicket ticket = findForOrganization(ticketId, sender.organizationId());
        return messageRepository.findAllByTicket_IdOrderByCreatedAtAsc(ticket.getId())
                .stream().map(this::toMessageResponse).toList();
    }

    @Override
    public SupportTicketMessageResponse replyAsOrganization(
            UUID ticketId,
            CreateSupportTicketMessageRequest request
    ) {
        TenantInfo sender = requireRole(UserRole.ADMIN);
        SupportTicket ticket = findForOrganization(ticketId, sender.organizationId());
        assertReplyAllowed(ticket);
        ticket.setStatus(SupportTicketStatus.IN_PROGRESS);
        ticketRepository.save(ticket);
        return toMessageResponse(saveMessage(ticket, sender, request.message()));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<SupportTicketResponse> findAllForPlatform(Pageable pageable) {
        requireRole(UserRole.SUPER_ADMIN);
        return ticketRepository.findAllByOrderByUpdatedAtDesc(pageable).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public SupportTicketResponse findForPlatform(UUID ticketId) {
        requireRole(UserRole.SUPER_ADMIN);
        return toResponse(findTicket(ticketId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SupportTicketMessageResponse> findMessagesForPlatform(UUID ticketId) {
        requireRole(UserRole.SUPER_ADMIN);
        SupportTicket ticket = findTicket(ticketId);
        return messageRepository.findAllByTicket_IdOrderByCreatedAtAsc(ticket.getId())
                .stream().map(this::toMessageResponse).toList();
    }

    @Override
    public SupportTicketMessageResponse replyAsPlatform(
            UUID ticketId,
            CreateSupportTicketMessageRequest request
    ) {
        TenantInfo sender = requireRole(UserRole.SUPER_ADMIN);
        SupportTicket ticket = findTicket(ticketId);
        assertReplyAllowed(ticket);
        ticket.setStatus(SupportTicketStatus.WAITING_FOR_CUSTOMER);
        ticketRepository.save(ticket);
        return toMessageResponse(saveMessage(ticket, sender, request.message()));
    }

    @Override
    public SupportTicketResponse updateStatus(UUID ticketId, UpdateSupportTicketStatusRequest request) {
        requireRole(UserRole.SUPER_ADMIN);
        SupportTicket ticket = findTicket(ticketId);
        if (ticket.getStatus() == SupportTicketStatus.CLOSED) {
            throw new BusinessException("Closed support tickets cannot be changed.");
        }
        ticket.setStatus(request.status());
        return toResponse(ticketRepository.save(ticket));
    }

    private TenantInfo requireRole(UserRole role) {
        TenantInfo currentUser = tenantService.getCurrentUser();
        if (currentUser == null || currentUser.role() != role) {
            throw new org.springframework.security.access.AccessDeniedException("You are not allowed to access support tickets.");
        }
        return currentUser;
    }

    private SupportTicket findForOrganization(UUID ticketId, UUID organizationId) {
        return ticketRepository.findByIdAndOrganization_Id(ticketId, organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Support ticket not found."));
    }

    private SupportTicket findTicket(UUID ticketId) {
        return ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Support ticket not found."));
    }

    private void assertReplyAllowed(SupportTicket ticket) {
        if (ticket.getStatus() == SupportTicketStatus.CLOSED
                || ticket.getStatus() == SupportTicketStatus.RESOLVED) {
            throw new BusinessException("Resolved or closed support tickets cannot receive new messages.");
        }
    }

    private SupportTicketMessage saveMessage(SupportTicket ticket, TenantInfo sender, String message) {
        SupportTicketMessage ticketMessage = new SupportTicketMessage();
        ticketMessage.setTicket(ticket);
        ticketMessage.setSenderUserId(sender.userId());
        ticketMessage.setSenderEmail(sender.email());
        ticketMessage.setSenderRole(sender.role());
        ticketMessage.setMessage(message.trim());
        return messageRepository.save(ticketMessage);
    }

    private SupportTicketResponse toResponse(SupportTicket ticket) {
        return new SupportTicketResponse(
                ticket.getId(),
                ticket.getOrganization().getId(),
                ticket.getOrganization().getName(),
                ticket.getSubject(),
                ticket.getCategory(),
                ticket.getPriority(),
                ticket.getStatus(),
                ticket.getCreatedByUserId(),
                ticket.getCreatedByEmail(),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt()
        );
    }

    private SupportTicketMessageResponse toMessageResponse(SupportTicketMessage message) {
        return new SupportTicketMessageResponse(
                message.getId(),
                message.getSenderUserId(),
                message.getSenderEmail(),
                message.getSenderRole(),
                message.getMessage(),
                message.getCreatedAt()
        );
    }
}
