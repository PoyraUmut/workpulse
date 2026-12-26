package com.workpulse.onboarding;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("dev")
class OnboardingApiIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldCreateWorkspaceOwnerTrialAndDefaultOrganizationSetupThroughHttpAndDatabase() throws Exception {
        String email = "workspace-" + UUID.randomUUID() + "@example.test";
        String request = objectMapper.writeValueAsString(Map.of(
                "companyName", "WorkPulse Onboarding Integration",
                "ownerFullName", "Workspace Owner",
                "email", email,
                "password", "Integration-test-password-2026"
        ));

        ResponseEntity<String> response = restTemplate.postForEntity(
                url("/api/v1/onboarding"),
                new HttpEntity<>(request, jsonHeaders()),
                String.class
        );

        assertThat(response.getStatusCode().value()).isEqualTo(201);
        JsonNode body = objectMapper.readTree(response.getBody());
        UUID organizationId = UUID.fromString(body.get("organizationId").asText());
        UUID userId = UUID.fromString(body.get("userId").asText());

        Map<String, Object> organization = jdbcTemplate.queryForMap(
                "select name, email, timezone, currency, status from organizations where id = ?",
                organizationId
        );
        assertThat(organization)
                .containsEntry("name", "WorkPulse Onboarding Integration")
                .containsEntry("email", email)
                .containsEntry("timezone", "Europe/Istanbul")
                .containsEntry("currency", "TRY")
                .containsEntry("status", "ACTIVE");

        Map<String, Object> owner = jdbcTemplate.queryForMap(
                "select full_name, email, role, enabled, is_organization_owner from users where id = ? and organization_id = ?",
                userId,
                organizationId
        );
        assertThat(owner)
                .containsEntry("full_name", "Workspace Owner")
                .containsEntry("email", email)
                .containsEntry("role", "ADMIN")
                .containsEntry("enabled", true)
                .containsEntry("is_organization_owner", true);

        Integer branchCount = jdbcTemplate.queryForObject(
                "select count(*) from branches where organization_id = ? and name = 'Merkez' and status = 'ACTIVE'",
                Integer.class,
                organizationId
        );
        assertThat(branchCount).isEqualTo(1);

        Integer departmentCount = jdbcTemplate.queryForObject(
                "select count(*) from departments where organization_id = ? and name = 'Genel' and status = 'ACTIVE'",
                Integer.class,
                organizationId
        );
        assertThat(departmentCount).isEqualTo(1);

        Integer settingsCount = jdbcTemplate.queryForObject(
                "select count(*) from organization_settings where organization_id = ? and company_language = 'tr'",
                Integer.class,
                organizationId
        );
        assertThat(settingsCount).isEqualTo(1);

        Map<String, Object> subscription = jdbcTemplate.queryForMap(
                "select plan_code, status, trial_started_at, trial_ends_at, current_period_start, current_period_end from subscriptions where organization_id = ?",
                organizationId
        );
        assertThat(subscription)
                .containsEntry("plan_code", "TRIAL")
                .containsEntry("status", "TRIALING");
        assertThat(subscription.get("trial_started_at")).isNotNull();
        assertThat(subscription.get("trial_ends_at")).isNotNull();
        assertThat(subscription.get("current_period_start")).isNotNull();
        assertThat(subscription.get("current_period_end")).isNotNull();
    }

    private HttpHeaders jsonHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }
}
