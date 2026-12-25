package com.workpulse.auth.service;

import com.workpulse.auth.dto.response.MfaSetupResponse;

import java.util.List;
import java.util.UUID;

public interface MfaService {

    MfaSetupResponse beginSetup();

    void confirmSetup(String code);

    void disable(String code);

    List<String> regenerateRecoveryCodes(String code);

    boolean consumeRecoveryCode(UUID userId, String code);

    boolean verifyLoginCode(UUID userId, String code);

}
