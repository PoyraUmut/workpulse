package com.workpulse.invitation.controller;

import com.workpulse.invitation.dto.request.ActivateInvitationRequest;
import com.workpulse.invitation.service.InvitationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/invitations")
@RequiredArgsConstructor
@Tag(name = "Invitations", description = "Employee invitation activation")
public class InvitationController {

    private final InvitationService invitationService;

    @PostMapping("/activate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Activate an employee account")
    public void activate(
            @Valid @RequestBody ActivateInvitationRequest request
    ) {
        invitationService.activate(request.token(), request.password());
    }
}
