package com.workpulse.auth.controller;

import com.workpulse.auth.dto.request.MfaCodeRequest;
import com.workpulse.auth.dto.response.MfaSetupResponse;
import com.workpulse.auth.service.MfaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/auth/mfa")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
@Tag(name = "Multi-factor authentication")
public class MfaController {

    private final MfaService mfaService;

    @PostMapping("/setup")
    @Operation(summary = "Generate a TOTP authenticator setup secret")
    public MfaSetupResponse setup() {
        return mfaService.beginSetup();
    }

    @PostMapping("/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Enable TOTP after verifying the authenticator code")
    public void confirm(@Valid @RequestBody MfaCodeRequest request) {
        mfaService.confirmSetup(request.code());
    }

    @PostMapping("/disable")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Disable optional TOTP authentication")
    public void disable(@Valid @RequestBody MfaCodeRequest request) {
        mfaService.disable(request.code());
    }

    @PostMapping("/recovery-codes")
    @Operation(summary = "Generate one-time recovery codes after TOTP verification")
    public List<String> regenerateRecoveryCodes(@Valid @RequestBody MfaCodeRequest request) {
        return mfaService.regenerateRecoveryCodes(request.code());
    }
}
