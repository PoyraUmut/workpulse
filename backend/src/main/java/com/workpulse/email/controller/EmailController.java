package com.workpulse.email.controller;

import com.workpulse.email.dto.request.EmailRequest;
import com.workpulse.email.dto.request.EmailTemplateRequest;
import com.workpulse.email.service.EmailService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Profile("dev")
@RestController
@RequestMapping("/api/v1/email")
@RequiredArgsConstructor
public class EmailController {

    private final EmailService emailService;

    @PostMapping("/test")
    public ResponseEntity<Void> sendTestEmail(
            @Valid @RequestBody EmailRequest request
    ) {
        emailService.sendEmail(request);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/test-template")
    public ResponseEntity<Void> sendTemplateEmail(
            @Valid @RequestBody EmailTemplateRequest request
    ) {
        emailService.sendTemplateEmail(request);
        return ResponseEntity.ok().build();
    }
}