package com.workpulse.support.service;

import com.workpulse.support.dto.request.CreateSupportTicketMessageRequest;
import com.workpulse.support.dto.request.CreateSupportTicketRequest;
import com.workpulse.support.dto.request.UpdateSupportTicketStatusRequest;
import com.workpulse.support.dto.response.SupportTicketMessageResponse;
import com.workpulse.support.dto.response.SupportTicketResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.UUID;

public interface SupportTicketService {

    SupportTicketResponse create(CreateSupportTicketRequest request);

    Page<SupportTicketResponse> findMine(Pageable pageable);

    SupportTicketResponse findMineById(UUID ticketId);

    List<SupportTicketMessageResponse> findMineMessages(UUID ticketId);

    SupportTicketMessageResponse replyAsOrganization(UUID ticketId, CreateSupportTicketMessageRequest request);

    Page<SupportTicketResponse> findAllForPlatform(Pageable pageable);

    SupportTicketResponse findForPlatform(UUID ticketId);

    List<SupportTicketMessageResponse> findMessagesForPlatform(UUID ticketId);

    SupportTicketMessageResponse replyAsPlatform(UUID ticketId, CreateSupportTicketMessageRequest request);

    SupportTicketResponse updateStatus(UUID ticketId, UpdateSupportTicketStatusRequest request);
}
