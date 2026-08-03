package com.workpulse.email.service.impl;

import com.workpulse.email.dto.request.EmailRequest;
import com.workpulse.email.dto.request.EmailTemplateRequest;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.thymeleaf.spring6.SpringTemplateEngine;

import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailServiceImplTest {
    @Mock JavaMailSender mailSender;
    @Mock SpringTemplateEngine templateEngine;
    @InjectMocks EmailServiceImpl emailService;

    @Test
    void sendEmail_shouldSendPlainTextMessage() {
        // Arrange
        EmailRequest request = new EmailRequest("user@test.com", "Welcome", "Hello");
        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);

        // Act
        emailService.sendEmail(request);

        // Assert
        verify(mailSender).send(captor.capture());
        SimpleMailMessage message = captor.getValue();
        assertEquals(request.to(), message.getTo()[0]);
        assertEquals(request.subject(), message.getSubject());
        assertEquals(request.body(), message.getText());
        verifyNoMoreInteractions(mailSender);
        verifyNoInteractions(templateEngine);
    }

    @Test
    void sendTemplateEmail_shouldRenderTemplateAndSendMimeMessage() {
        // Arrange
        EmailTemplateRequest request = new EmailTemplateRequest(
                "user@test.com",
                "Welcome",
                "welcome",
                Map.of("name", "Ada")
        );
        MimeMessage message = new MimeMessage(Session.getInstance(new Properties()));
        when(templateEngine.process(any(String.class), any())).thenReturn("<h1>Hello Ada</h1>");
        when(mailSender.createMimeMessage()).thenReturn(message);

        // Act
        emailService.sendTemplateEmail(request);

        // Assert
        verify(templateEngine).process(eq(request.templateName()), any());
        verify(mailSender).createMimeMessage();
        verify(mailSender).send(message);
        verifyNoMoreInteractions(mailSender, templateEngine);
    }
}
