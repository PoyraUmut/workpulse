package com.workpulse.document;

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
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("dev")
@TestPropertySource(properties = "app.storage.provider=local")
class DocumentSubscriptionApiIntegrationTest {

    private static final String PASSWORD = "Integration-test-password-2026";

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    @Test
    void shouldUploadDownloadAuthorizeAndDeleteEmployeeDocumentThroughHttpAndDatabase() throws Exception {
        TestUsers users = createTestUsers();
        String adminToken = token(users.adminUserId(), users.organizationId(), users.adminEmail(), UserRole.ADMIN);
        String employeeToken = token(users.employeeUserId(), users.organizationId(), users.employeeEmail(), UserRole.EMPLOYEE);
        byte[] pdf = "%PDF-1.7\nWorkPulse integration document".getBytes(StandardCharsets.UTF_8);

        MultiValueMap<String, Object> parts = new LinkedMultiValueMap<>();
        parts.add("file", new ByteArrayResource(pdf) {
            @Override
            public String getFilename() {
                return "employee-record.pdf";
            }
        });
        HttpHeaders requestPartHeaders = new HttpHeaders();
        requestPartHeaders.setContentType(MediaType.APPLICATION_JSON);
        parts.add("request", new HttpEntity<>(
                objectMapper.writeValueAsString(Map.of(
                        "employeeId", users.documentEmployeeId().toString(),
                        "category", "OTHER"
                )),
                requestPartHeaders
        ));
        HttpHeaders uploadHeaders = bearerHeaders(adminToken);
        uploadHeaders.setContentType(MediaType.MULTIPART_FORM_DATA);

        ResponseEntity<String> upload = restTemplate.exchange(
                url("/api/v1/documents"),
                HttpMethod.POST,
                new HttpEntity<>(parts, uploadHeaders),
                String.class
        );

        assertThat(upload.getStatusCode().value()).isEqualTo(200);
        JsonNode uploadedDocument = objectMapper.readTree(upload.getBody());
        String documentId = uploadedDocument.get("id").asText();
        assertThat(uploadedDocument.get("fileName").asText()).isEqualTo("employee-record.pdf");
        assertThat(uploadedDocument.get("fileType").asText()).isEqualTo("application/pdf");

        Integer persistedDocuments = jdbcTemplate.queryForObject(
                "select count(*) from documents where id = ? and employee_id = ? and organization_id = ?",
                Integer.class,
                UUID.fromString(documentId),
                users.documentEmployeeId(),
                users.organizationId()
        );
        assertThat(persistedDocuments).isEqualTo(1);

        ResponseEntity<byte[]> download = restTemplate.exchange(
                url("/api/v1/documents/" + documentId + "/download"),
                HttpMethod.GET,
                new HttpEntity<>(bearerHeaders(adminToken)),
                byte[].class
        );
        assertThat(download.getStatusCode().value()).isEqualTo(200);
        assertThat(download.getBody()).containsExactly(pdf);

        ResponseEntity<String> employeeDocuments = restTemplate.exchange(
                url("/api/v1/documents"),
                HttpMethod.GET,
                new HttpEntity<>(bearerHeaders(employeeToken)),
                String.class
        );
        assertThat(employeeDocuments.getStatusCode().value()).isEqualTo(200);

        ResponseEntity<String> employeeDownload = restTemplate.exchange(
                url("/api/v1/documents/" + documentId + "/download"),
                HttpMethod.GET,
                new HttpEntity<>(bearerHeaders(employeeToken)),
                String.class
        );
        assertThat(employeeDownload.getStatusCode().value()).isEqualTo(403);
        assertThat(employeeDownload.getHeaders().containsKey(HttpHeaders.CONTENT_DISPOSITION)).isFalse();

        ResponseEntity<Void> deletion = restTemplate.exchange(
                url("/api/v1/documents/" + documentId),
                HttpMethod.DELETE,
                new HttpEntity<>(bearerHeaders(adminToken)),
                Void.class
        );
        assertThat(deletion.getStatusCode().value()).isEqualTo(204);

        Integer remainingDocuments = jdbcTemplate.queryForObject(
                "select count(*) from documents where id = ?",
                Integer.class,
                UUID.fromString(documentId)
        );
        assertThat(remainingDocuments).isZero();
    }

    @Test
    void shouldSubmitReviewAndActivateSubscriptionPaymentThroughHttpAndDatabase() throws Exception {
        TestUsers users = createTestUsers();
        String adminToken = token(users.adminUserId(), users.organizationId(), users.adminEmail(), UserRole.ADMIN);
        String superAdminToken = token(
                users.superAdminUserId(),
                users.organizationId(),
                users.superAdminEmail(),
                UserRole.SUPER_ADMIN
        );

        ResponseEntity<String> currentSubscription = restTemplate.exchange(
                url("/api/v1/subscriptions/me"),
                HttpMethod.GET,
                new HttpEntity<>(bearerHeaders(adminToken)),
                String.class
        );
        assertThat(currentSubscription.getStatusCode().value()).isEqualTo(200);
        assertThat(objectMapper.readTree(currentSubscription.getBody()).get("status").asText()).isEqualTo("TRIALING");

        ResponseEntity<String> submission = restTemplate.exchange(
                url("/api/v1/subscriptions/payments"),
                HttpMethod.POST,
                new HttpEntity<>(objectMapper.writeValueAsString(Map.of(
                        "planCode", "BASIC",
                        "billingPeriod", "MONTHLY",
                        "amount", new BigDecimal("1200.00"),
                        "transferReference", "WP-TEST-" + users.organizationId(),
                        "note", "Subscription API integration"
                )), bearerHeaders(adminToken)),
                String.class
        );
        assertThat(submission.getStatusCode().value()).isEqualTo(200);
        JsonNode submittedPayment = objectMapper.readTree(submission.getBody());
        String paymentId = submittedPayment.get("id").asText();
        assertThat(submittedPayment.get("status").asText()).isEqualTo("PENDING");

        ResponseEntity<String> adminHistory = restTemplate.exchange(
                url("/api/v1/subscriptions/payments/mine"),
                HttpMethod.GET,
                new HttpEntity<>(bearerHeaders(adminToken)),
                String.class
        );
        assertThat(adminHistory.getStatusCode().value()).isEqualTo(200);
        assertThat(adminHistory.getBody()).contains(paymentId);

        ResponseEntity<String> pendingPayments = restTemplate.exchange(
                url("/api/v1/subscriptions/payments/pending"),
                HttpMethod.GET,
                new HttpEntity<>(bearerHeaders(superAdminToken)),
                String.class
        );
        assertThat(pendingPayments.getStatusCode().value()).isEqualTo(200);
        assertThat(pendingPayments.getBody()).contains(paymentId);

        ResponseEntity<String> approval = restTemplate.exchange(
                url("/api/v1/subscriptions/payments/" + paymentId + "/approve"),
                HttpMethod.POST,
                new HttpEntity<>(objectMapper.writeValueAsString(Map.of(
                        "verifiedAmount", new BigDecimal("1200.00"),
                        "reviewNote", "Verified in integration test"
                )), bearerHeaders(superAdminToken)),
                String.class
        );
        assertThat(approval.getStatusCode().value()).isEqualTo(200);
        JsonNode approvedPayment = objectMapper.readTree(approval.getBody());
        assertThat(approvedPayment.get("status").asText()).isEqualTo("APPROVED");
        assertThat(approvedPayment.get("periodStart").isNull()).isFalse();
        assertThat(approvedPayment.get("periodEnd").isNull()).isFalse();
        assertThat(approvedPayment.get("employeeCountSnapshot").asInt()).isEqualTo(1);

        ResponseEntity<String> activeSubscription = restTemplate.exchange(
                url("/api/v1/subscriptions/me"),
                HttpMethod.GET,
                new HttpEntity<>(bearerHeaders(adminToken)),
                String.class
        );
        assertThat(activeSubscription.getStatusCode().value()).isEqualTo(200);
        JsonNode subscription = objectMapper.readTree(activeSubscription.getBody());
        assertThat(subscription.get("status").asText()).isEqualTo("ACTIVE");
        assertThat(subscription.get("planCode").asText()).isEqualTo("BASIC");

        String persistedStatus = jdbcTemplate.queryForObject(
                "select status from subscriptions where organization_id = ?",
                String.class,
                users.organizationId()
        );
        assertThat(persistedStatus).isEqualTo("ACTIVE");

        Integer persistedSnapshot = jdbcTemplate.queryForObject(
                "select employee_count_snapshot from subscription_payments where id = ?",
                Integer.class,
                UUID.fromString(paymentId)
        );
        assertThat(persistedSnapshot).isEqualTo(1);

        ResponseEntity<String> cancellation = restTemplate.exchange(
                url("/api/v1/subscriptions/cancellation"),
                HttpMethod.POST,
                new HttpEntity<>(bearerHeaders(adminToken)),
                String.class
        );
        assertThat(cancellation.getStatusCode().value()).isEqualTo(200);
        JsonNode cancellationResponse = objectMapper.readTree(cancellation.getBody());
        assertThat(cancellationResponse.get("status").asText()).isEqualTo("ACTIVE");
        assertThat(cancellationResponse.get("cancelAtPeriodEnd").asBoolean()).isTrue();

        Integer cancellationScheduled = jdbcTemplate.queryForObject(
                "select count(*) from subscriptions where organization_id = ? and status = 'ACTIVE' and cancel_at_period_end = true",
                Integer.class,
                users.organizationId()
        );
        assertThat(cancellationScheduled).isEqualTo(1);

        ResponseEntity<String> accessDuringActivePeriod = restTemplate.exchange(
                url("/api/v1/dashboard"),
                HttpMethod.GET,
                new HttpEntity<>(bearerHeaders(adminToken)),
                String.class
        );
        assertThat(accessDuringActivePeriod.getStatusCode().value()).isEqualTo(200);

        jdbcTemplate.update(
                "update subscriptions set current_period_start = ?, current_period_end = ?, updated_at = ? where organization_id = ?",
                Timestamp.valueOf(LocalDateTime.now(ZoneOffset.UTC).minusDays(2)),
                Timestamp.valueOf(LocalDateTime.now(ZoneOffset.UTC).minusDays(1)),
                Timestamp.valueOf(LocalDateTime.now(ZoneOffset.UTC)),
                users.organizationId()
        );
        ResponseEntity<String> cancelledSubscription = restTemplate.exchange(
                url("/api/v1/subscriptions/me"),
                HttpMethod.GET,
                new HttpEntity<>(bearerHeaders(adminToken)),
                String.class
        );
        assertThat(cancelledSubscription.getStatusCode().value()).isEqualTo(200);
        assertThat(objectMapper.readTree(cancelledSubscription.getBody()).get("status").asText()).isEqualTo("CANCELLED");

        jdbcTemplate.update(
                "update subscriptions set status = 'TRIALING', cancel_at_period_end = false, trial_started_at = ?, trial_ends_at = ?, updated_at = ? where organization_id = ?",
                Timestamp.valueOf(LocalDateTime.now(ZoneOffset.UTC).minusDays(2)),
                Timestamp.valueOf(LocalDateTime.now(ZoneOffset.UTC).minusDays(1)),
                Timestamp.valueOf(LocalDateTime.now(ZoneOffset.UTC)),
                users.organizationId()
        );
        ResponseEntity<String> expiredTrial = restTemplate.exchange(
                url("/api/v1/subscriptions/me"),
                HttpMethod.GET,
                new HttpEntity<>(bearerHeaders(adminToken)),
                String.class
        );
        assertThat(expiredTrial.getStatusCode().value()).isEqualTo(200);
        assertThat(objectMapper.readTree(expiredTrial.getBody()).get("status").asText()).isEqualTo("EXPIRED");

        ResponseEntity<String> expiredWorkspaceAccess = restTemplate.exchange(
                url("/api/v1/dashboard"),
                HttpMethod.GET,
                new HttpEntity<>(bearerHeaders(adminToken)),
                String.class
        );
        assertThat(expiredWorkspaceAccess.getStatusCode().value()).isEqualTo(402);
    }

    private TestUsers createTestUsers() {
        UUID organizationId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();
        UUID departmentId = UUID.randomUUID();
        UUID employeeId = UUID.randomUUID();
        UUID documentEmployeeId = UUID.randomUUID();
        UUID adminUserId = UUID.randomUUID();
        UUID superAdminUserId = UUID.randomUUID();
        UUID employeeUserId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        Timestamp timestamp = Timestamp.valueOf(now);
        String passwordHash = passwordEncoder.encode(PASSWORD);

        jdbcTemplate.update(
                "insert into organizations (id, name, email, phone, timezone, currency, status, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                organizationId, "Document Subscription API Test " + organizationId,
                "org-" + organizationId + "@example.test", "+900000000000",
                "Europe/Istanbul", "TRY", "ACTIVE", timestamp, timestamp
        );
        jdbcTemplate.update(
                "insert into branches (id, organization_id, name, status, created_at, updated_at) values (?, ?, ?, ?, ?, ?)",
                branchId, organizationId, "Test Branch", "ACTIVE", timestamp, timestamp
        );
        jdbcTemplate.update(
                "insert into departments (id, organization_id, name, status, created_at, updated_at) values (?, ?, ?, ?, ?, ?)",
                departmentId, organizationId, "Test Department", "ACTIVE", timestamp, timestamp
        );
        jdbcTemplate.update(
                "insert into employees (id, organization_id, department_id, branch_id, manager_id, first_name, last_name, email, phone, job_title, hire_date, salary, status, is_owner, is_manager, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                employeeId, organizationId, departmentId, branchId, null, "API", "Employee",
                "employee-" + employeeId + "@example.test", "+900000000001", "Employee",
                LocalDate.now().minusYears(2), new BigDecimal("50000.00"),
                "ACTIVE", false, false, timestamp, timestamp
        );
        jdbcTemplate.update(
                "insert into employees (id, organization_id, department_id, branch_id, manager_id, first_name, last_name, email, phone, job_title, hire_date, salary, status, is_owner, is_manager, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                documentEmployeeId, organizationId, departmentId, branchId, null, "Other", "Employee",
                "other-employee-" + documentEmployeeId + "@example.test", "+900000000002", "Employee",
                LocalDate.now().minusYears(1), new BigDecimal("40000.00"),
                "ACTIVE", false, false, timestamp, timestamp
        );
        jdbcTemplate.update(
                "insert into employee_employment_periods (id, employee_id, organization_id, start_date, end_date, termination_reason, end_date_estimated, is_current, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                UUID.randomUUID(), employeeId, organizationId, LocalDate.now().minusYears(2),
                null, null, false, true, timestamp, timestamp
        );

        String adminEmail = "admin-" + organizationId + "@example.test";
        String superAdminEmail = "super-admin-" + organizationId + "@example.test";
        String employeeEmail = "employee-" + employeeId + "@example.test";
        jdbcTemplate.update(
                "insert into users (id, organization_id, employee_id, email, password, role, enabled, is_organization_owner, token_version, mfa_enabled, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                adminUserId, organizationId, null, adminEmail, passwordHash,
                "ADMIN", true, false, 0, true, timestamp, timestamp
        );
        jdbcTemplate.update(
                "insert into users (id, organization_id, employee_id, email, password, role, enabled, is_organization_owner, token_version, mfa_enabled, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                superAdminUserId, organizationId, null, superAdminEmail, passwordHash,
                "SUPER_ADMIN", true, false, 0, false, timestamp, timestamp
        );
        jdbcTemplate.update(
                "insert into users (id, organization_id, employee_id, email, password, role, enabled, is_organization_owner, token_version, mfa_enabled, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                employeeUserId, organizationId, employeeId, employeeEmail, passwordHash,
                "EMPLOYEE", true, false, 0, false, timestamp, timestamp
        );
        jdbcTemplate.update(
                "insert into subscriptions (id, organization_id, plan_code, status, trial_started_at, trial_ends_at, current_period_start, current_period_end, cancel_at_period_end, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                UUID.randomUUID(), organizationId, "TRIAL", "TRIALING",
                timestamp, Timestamp.valueOf(now.plusDays(30)), timestamp,
                Timestamp.valueOf(now.plusDays(30)), false, timestamp, timestamp
        );

        return new TestUsers(
                organizationId,
                employeeId,
                documentEmployeeId,
                adminUserId,
                superAdminUserId,
                adminEmail,
                superAdminEmail,
                employeeEmail,
                employeeUserId
        );
    }

    private String token(UUID userId, UUID organizationId, String email, UserRole role) {
        User user = org.mockito.Mockito.mock(User.class);
        Organization organization = org.mockito.Mockito.mock(Organization.class);
        org.mockito.Mockito.when(user.getId()).thenReturn(userId);
        org.mockito.Mockito.when(user.getOrganization()).thenReturn(organization);
        org.mockito.Mockito.when(organization.getId()).thenReturn(organizationId);
        org.mockito.Mockito.when(user.getRole()).thenReturn(role);
        org.mockito.Mockito.when(user.getTokenVersion()).thenReturn(0);
        org.mockito.Mockito.when(user.getEmail()).thenReturn(email);
        return jwtService.generateToken(user);
    }

    private String login(String email) throws Exception {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        String body = objectMapper.writeValueAsString(Map.of("email", email, "password", PASSWORD));
        ResponseEntity<String> response = restTemplate.postForEntity(
                url("/api/v1/auth/login"),
                new HttpEntity<>(body, headers),
                String.class
        );
        assertThat(response.getStatusCode().value()).isEqualTo(200);
        JsonNode json = objectMapper.readTree(response.getBody());
        assertThat(json.get("mfaRequired").asBoolean()).isFalse();
        assertThat(json.get("mfaSetupRequired").asBoolean()).isFalse();
        return json.get("accessToken").asText();
    }

    private HttpHeaders bearerHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    private record TestUsers(
            UUID organizationId,
            UUID employeeId,
            UUID documentEmployeeId,
            UUID adminUserId,
            UUID superAdminUserId,
            String adminEmail,
            String superAdminEmail,
            String employeeEmail,
            UUID employeeUserId
    ) {
    }
}
