package com.workpulse.email.service;

import com.workpulse.email.dto.request.EmailRequest;
import com.workpulse.email.dto.request.EmailTemplateRequest;

public interface EmailService {

    void sendEmail(EmailRequest request);

    void sendTemplateEmail(EmailTemplateRequest request);

}