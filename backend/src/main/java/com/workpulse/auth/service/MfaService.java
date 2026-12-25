package com.workpulse.auth.service;

import com.workpulse.auth.dto.response.MfaSetupResponse;

public interface MfaService {

    MfaSetupResponse beginSetup();

    void confirmSetup(String code);

    void disable(String code);

}
