package com.workpulse.invitation.controller;

import com.workpulse.invitation.dto.request.ActivateInvitationRequest;
import com.workpulse.invitation.service.InvitationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/invitations")
@RequiredArgsConstructor
@Tag(name = "Invitations", description = "Employee invitation activation")
public class InvitationController {

    private final InvitationService invitationService;


    @PostMapping("/employees/{employeeId}/resend")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @Operation(summary = "Resend an employee account invitation")
    public void resend(@PathVariable UUID employeeId) {
        invitationService.resendInvitation(employeeId);
    }

    @PostMapping("/activate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Activate an employee account")
    public void activate(
            @Valid @RequestBody ActivateInvitationRequest request
    ) {
        invitationService.activate(request.token(), request.password());
    }
}
