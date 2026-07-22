package com.workpulse.email.service.impl;

import com.workpulse.email.dto.request.EmailRequest;
import com.workpulse.email.dto.request.EmailTemplateRequest;
import com.workpulse.email.exception.EmailException;
import com.workpulse.email.service.EmailService;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;
    private final SpringTemplateEngine templateEngine;

    @Async
    @Override
    public void sendEmail(EmailRequest request) {

        SimpleMailMessage message = new SimpleMailMessage();

        message.setTo(request.to());
        message.setSubject(request.subject());
        message.setText(request.body());

        mailSender.send(message);
    }

    @Async
    @Override
    public void sendTemplateEmail(EmailTemplateRequest request) {

        Context context = new Context();
        context.setVariables(request.variables());

        String html = templateEngine.process(request.templateName(), context);

        MimeMessage message = mailSender.createMimeMessage();

        try {

            MimeMessageHelper helper = new MimeMessageHelper(message, true);

            helper.setTo(request.to());
            helper.setSubject(request.subject());
            helper.setText(html, true);

            mailSender.send(message);

        } catch (MessagingException e) {
            throw new EmailException("Failed to send template email.", e);
        }
    }
}