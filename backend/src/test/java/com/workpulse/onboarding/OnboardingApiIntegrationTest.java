package com.workpulse.onboarding;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.workpulse.auth.entity.User;
import com.workpulse.auth.enums.UserRole;
import com.workpulse.organization.entity.Organization;
import com.workpulse.security.jwt.JwtService;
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

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

import org.mockito.Mockito;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("dev")
class OnboardingApiIntegrationTest {

    private static final Pattern INVITATION_TOKEN = Pattern.compile("\\\\?token=([a-f0-9-]+)");

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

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

        jdbcTemplate.update("update users set mfa_enabled = true where id = ?", userId);
        User adminUser = Mockito.mock(User.class);
        Organization adminOrganization = Mockito.mock(Organization.class);
        Mockito.when(adminUser.getId()).thenReturn(userId);
        Mockito.when(adminUser.getOrganization()).thenReturn(adminOrganization);
        Mockito.when(adminOrganization.getId()).thenReturn(organizationId);
        Mockito.when(adminUser.getRole()).thenReturn(UserRole.ADMIN);
        Mockito.when(adminUser.getTokenVersion()).thenReturn(0);
        Mockito.when(adminUser.getEmail()).thenReturn(email);
        String adminToken = jwtService.generateToken(adminUser);
        UUID branchId = jdbcTemplate.queryForObject(
                "select id from branches where organization_id = ? and name = 'Merkez'",
                UUID.class,
                organizationId
        );
        UUID departmentId = jdbcTemplate.queryForObject(
                "select id from departments where organization_id = ? and name = 'Genel'",
                UUID.class,
                organizationId
        );
        String employeeEmail = "new-hire-" + organizationId + "@example.test";
        ResponseEntity<String> employeeCreation = restTemplate.postForEntity(
                url("/api/v1/employees"),
                new HttpEntity<>(objectMapper.writeValueAsString(Map.of(
                        "firstName", "New",
                        "lastName", "Hire",
                        "email", employeeEmail,
                        "phone", "+900000000003",
                        "jobTitle", "Operations",
                        "hireDate", LocalDate.now(ZoneId.of("Europe/Istanbul")).toString(),
                        "salary", 35000,
                        "departmentId", departmentId,
                        "branchId", branchId,
                        "isManager", false
                )), bearerHeaders(adminToken)),
                String.class
        );
        assertThat(employeeCreation.getStatusCode().value()).isEqualTo(201);
        UUID employeeId = UUID.fromString(objectMapper.readTree(employeeCreation.getBody()).get("id").asText());

        String invitationBody = jdbcTemplate.queryForObject(
                "select body from email_outbox where recipient = ? order by created_at desc limit 1",
                String.class,
                employeeEmail
        );
        Matcher invitationMatcher = INVITATION_TOKEN.matcher(invitationBody);
        assertThat(invitationMatcher.find()).isTrue();
        ResponseEntity<String> activation = restTemplate.postForEntity(
                url("/api/v1/invitations/activate"),
                new HttpEntity<>(objectMapper.writeValueAsString(Map.of(
                        "token", invitationMatcher.group(1),
                        "password", "New-employee-password-2026"
                )), jsonHeaders()),
                String.class
        );
        assertThat(activation.getStatusCode().value()).isEqualTo(204);

        Integer activeEmployeeCount = jdbcTemplate.queryForObject(
                "select count(*) from employees employee join users account on account.employee_id = employee.id and account.organization_id = employee.organization_id where employee.id = ? and employee.organization_id = ? and employee.status = 'ACTIVE' and account.enabled = true",
                Integer.class,
                employeeId,
                organizationId
        );
        assertThat(activeEmployeeCount).isEqualTo(1);

        Integer employmentHistoryCount = jdbcTemplate.queryForObject(
                "select count(*) from employee_employment_periods where employee_id = ? and organization_id = ? and is_current = true",
                Integer.class,
                employeeId,
                organizationId
        );
        assertThat(employmentHistoryCount).isEqualTo(1);
    }

    private HttpHeaders bearerHeaders(String token) {
        HttpHeaders headers = jsonHeaders();
        headers.setBearerAuth(token);
        return headers;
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
