package com.workpulse.email.service.impl;

import com.workpulse.email.dto.request.EmailRequest;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.util.ReflectionTestUtils;
import org.thymeleaf.spring6.SpringTemplateEngine;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class EmailServiceSmtpIntegrationTest {

    @Test
    void shouldDeliverEmailThroughRealSmtpServer() throws Exception {
        String host = System.getenv("SMTP_TEST_HOST");
        String portValue = System.getenv("SMTP_TEST_PORT");
        String apiEndpoint = System.getenv("SMTP_TEST_API_ENDPOINT");
        assumeTrue(host != null && portValue != null && apiEndpoint != null);

        JavaMailSenderImpl mailSender = new JavaMailSenderImpl();
        mailSender.setHost(host);
        mailSender.setPort(Integer.parseInt(portValue));
        mailSender.setDefaultEncoding("UTF-8");
        Properties properties = mailSender.getJavaMailProperties();
        properties.put("mail.smtp.auth", "false");
        properties.put("mail.smtp.starttls.enable", "false");
        properties.put("mail.smtp.connectiontimeout", "3000");
        properties.put("mail.smtp.timeout", "3000");

        EmailServiceImpl emailService = new EmailServiceImpl(mailSender, new SpringTemplateEngine());
        ReflectionTestUtils.setField(emailService, "fromAddress", "no-reply@workpulse.test");
        String recipient = "storage-release-" + System.nanoTime() + "@workpulse.test";
        String subject = "WorkPulse SMTP integration " + System.nanoTime();
        emailService.sendEmail(new EmailRequest(recipient, subject, "Transactional SMTP delivery check."));

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder(URI.create(apiEndpoint)).GET().build();
        String messages = "";
        for (int attempt = 0; attempt < 20; attempt++) {
            messages = client.send(request, HttpResponse.BodyHandlers.ofString()).body();
            if (messages.contains(subject) && messages.contains(recipient)) {
                break;
            }
            Thread.sleep(250);
        }

        assertTrue(messages.contains(subject));
        assertTrue(messages.contains(recipient));
    }
}
