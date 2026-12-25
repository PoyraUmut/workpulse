package com.workpulse.support.controller;

import com.workpulse.support.dto.request.CreateSupportTicketMessageRequest;
import com.workpulse.support.dto.request.CreateSupportTicketRequest;
import com.workpulse.support.dto.request.UpdateSupportTicketStatusRequest;
import com.workpulse.support.dto.response.SupportTicketMessageResponse;
import com.workpulse.support.dto.response.SupportTicketResponse;
import com.workpulse.support.service.SupportTicketService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/support/tickets")
@RequiredArgsConstructor
public class SupportTicketController {

    private final SupportTicketService supportTicketService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public SupportTicketResponse create(@Valid @RequestBody CreateSupportTicketRequest request) {
        return supportTicketService.create(request);
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Page<SupportTicketResponse> findMine(Pageable pageable) {
        return supportTicketService.findMine(pageable);
    }

    @GetMapping("/{ticketId}")
    @PreAuthorize("hasRole('ADMIN')")
    public SupportTicketResponse findMineById(@PathVariable UUID ticketId) {
        return supportTicketService.findMineById(ticketId);
    }

    @GetMapping("/{ticketId}/messages")
    @PreAuthorize("hasRole('ADMIN')")
    public List<SupportTicketMessageResponse> findMineMessages(@PathVariable UUID ticketId) {
        return supportTicketService.findMineMessages(ticketId);
    }

    @PostMapping("/{ticketId}/messages")
    @PreAuthorize("hasRole('ADMIN')")
    public SupportTicketMessageResponse replyAsOrganization(
            @PathVariable UUID ticketId,
            @Valid @RequestBody CreateSupportTicketMessageRequest request
    ) {
        return supportTicketService.replyAsOrganization(ticketId, request);
    }

    @GetMapping("/platform")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Page<SupportTicketResponse> findAllForPlatform(Pageable pageable) {
        return supportTicketService.findAllForPlatform(pageable);
    }

    @GetMapping("/platform/{ticketId}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public SupportTicketResponse findForPlatform(@PathVariable UUID ticketId) {
        return supportTicketService.findForPlatform(ticketId);
    }

    @GetMapping("/platform/{ticketId}/messages")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public List<SupportTicketMessageResponse> findMessagesForPlatform(@PathVariable UUID ticketId) {
        return supportTicketService.findMessagesForPlatform(ticketId);
    }

    @PostMapping("/platform/{ticketId}/messages")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public SupportTicketMessageResponse replyAsPlatform(
            @PathVariable UUID ticketId,
            @Valid @RequestBody CreateSupportTicketMessageRequest request
    ) {
        return supportTicketService.replyAsPlatform(ticketId, request);
    }

    @PatchMapping("/platform/{ticketId}/status")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public SupportTicketResponse updateStatus(
            @PathVariable UUID ticketId,
            @Valid @RequestBody UpdateSupportTicketStatusRequest request
    ) {
        return supportTicketService.updateStatus(ticketId, request);
    }
}
