package com.workpulse.leave;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("dev")
class LeaveApiIntegrationTest {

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

    @Test
    void shouldCompleteEmployeeLeaveSubmissionAndManagerApprovalThroughHttpAndDatabase() throws Exception {
        TestUsers users = createTestUsers();
        String employeeToken = login(users.employeeEmail());
        String managerToken = login(users.managerEmail());
        LocalDate leaveDate = nextWeekday();

        HttpHeaders employeeHeaders = bearerHeaders(employeeToken);
        String leaveRequest = objectMapper.writeValueAsString(java.util.Map.of(
                "leaveType", "SICK",
                "startDate", leaveDate.toString(),
                "endDate", leaveDate.toString(),
                "reason", "Integration workflow"
        ));

        ResponseEntity<String> submission = restTemplate.exchange(
                url("/api/v1/leaves/me"),
                HttpMethod.POST,
                new HttpEntity<>(leaveRequest, employeeHeaders),
                String.class
        );

        assertThat(submission.getStatusCode().value()).isEqualTo(201);
        JsonNode submittedLeave = objectMapper.readTree(submission.getBody());
        String leaveId = submittedLeave.get("id").asText();
        assertThat(submittedLeave.get("status").asText()).isEqualTo("PENDING");

        Integer persistedPending = jdbcTemplate.queryForObject(
                "select count(*) from leave_requests where id = ? and employee_id = ? and status = 'PENDING'",
                Integer.class,
                UUID.fromString(leaveId),
                users.employeeId()
        );
        assertThat(persistedPending).isEqualTo(1);

        ResponseEntity<String> employeeList = restTemplate.exchange(
                url("/api/v1/leaves/me"),
                HttpMethod.GET,
                new HttpEntity<>(employeeHeaders),
                String.class
        );
        assertThat(employeeList.getStatusCode().value()).isEqualTo(200);
        assertThat(employeeList.getBody()).contains(leaveId);

        ResponseEntity<String> approval = restTemplate.exchange(
                url("/api/v1/leaves/" + leaveId + "/approve"),
                HttpMethod.PUT,
                new HttpEntity<>(bearerHeaders(managerToken)),
                String.class
        );

        assertThat(approval.getStatusCode().value()).isEqualTo(200);
        assertThat(objectMapper.readTree(approval.getBody()).get("status").asText()).isEqualTo("APPROVED");

        MapRow persistedApproval = jdbcTemplate.queryForObject(
                "select status, approved_by from leave_requests where id = ?",
                (rs, rowNum) -> new MapRow(rs.getString("status"), rs.getObject("approved_by", UUID.class)),
                UUID.fromString(leaveId)
        );
        assertThat(persistedApproval).isNotNull();
        assertThat(persistedApproval.status()).isEqualTo("APPROVED");
        assertThat(persistedApproval.approvedBy()).isEqualTo(users.managerId());

        Integer notificationCount = jdbcTemplate.queryForObject(
                "select count(*) from notifications where user_id = ? and type = 'LEAVE'",
                Integer.class,
                users.employeeUserId()
        );
        assertThat(notificationCount).isEqualTo(1);
    }

    @Test
    void shouldRejectUnauthenticatedRequestToEmployeeLeaveEndpoint() {
        assertUnauthorized(HttpMethod.GET, "/api/v1/leaves/me", null);
    }

    @Test
    void shouldRejectUnauthenticatedEmployeeLeaveSubmission() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        String request = """
                {
                  "leaveType": "ANNUAL",
                  "startDate": "2027-01-04",
                  "endDate": "2027-01-05",
                  "reason": "Integration test"
                }
                """;

        assertUnauthorized(HttpMethod.POST, "/api/v1/leaves/me", new HttpEntity<>(request, headers));
    }

    @Test
    void shouldRejectUnauthenticatedLeaveBalanceRequest() {
        assertUnauthorized(HttpMethod.GET, "/api/v1/leaves/me/balance", null);
    }

    @Test
    void shouldRejectUnauthenticatedManagerLeaveApproval() {
        assertUnauthorized(
                HttpMethod.PUT,
                "/api/v1/leaves/" + UUID.randomUUID() + "/approve",
                null
        );
    }

    private TestUsers createTestUsers() {
        UUID organizationId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();
        UUID departmentId = UUID.randomUUID();
        UUID managerId = UUID.randomUUID();
        UUID employeeId = UUID.randomUUID();
        UUID managerUserId = UUID.randomUUID();
        UUID employeeUserId = UUID.randomUUID();
        var now = java.sql.Timestamp.valueOf(java.time.LocalDateTime.now());
        String passwordHash = passwordEncoder.encode(PASSWORD);

        jdbcTemplate.update(
                "insert into organizations (id, name, email, phone, timezone, currency, status, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                organizationId, "Leave API Test " + organizationId, "org-" + organizationId + "@example.test",
                "+900000000000", "Europe/Istanbul", "TRY", "ACTIVE", now, now
        );
        jdbcTemplate.update(
                "insert into branches (id, organization_id, name, status, created_at, updated_at) values (?, ?, ?, ?, ?, ?)",
                branchId, organizationId, "Test Branch", "ACTIVE", now, now
        );
        jdbcTemplate.update(
                "insert into departments (id, organization_id, name, status, created_at, updated_at) values (?, ?, ?, ?, ?, ?)",
                departmentId, organizationId, "Test Department", "ACTIVE", now, now
        );
        jdbcTemplate.update(
                "insert into employees (id, organization_id, department_id, branch_id, manager_id, first_name, last_name, email, phone, job_title, hire_date, salary, status, is_owner, is_manager, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                managerId, organizationId, departmentId, branchId, null, "Test", "Manager",
                "manager-" + managerId + "@example.test", "+900000000001", "Manager",
                LocalDate.now().minusYears(2), 50000, "ACTIVE", false, true, now, now
        );
        jdbcTemplate.update(
                "insert into employees (id, organization_id, department_id, branch_id, manager_id, first_name, last_name, email, phone, job_title, hire_date, salary, status, is_owner, is_manager, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                employeeId, organizationId, departmentId, branchId, managerId, "Test", "Employee",
                "employee-" + employeeId + "@example.test", "+900000000002", "Employee",
                LocalDate.now().minusYears(1), 30000, "ACTIVE", false, false, now, now
        );

        String managerEmail = "manager-" + managerId + "@example.test";
        String employeeEmail = "employee-" + employeeId + "@example.test";
        jdbcTemplate.update(
                "insert into users (id, organization_id, employee_id, email, password, role, enabled, is_organization_owner, token_version, mfa_enabled, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                managerUserId, organizationId, managerId, managerEmail, passwordHash,
                "MANAGER", true, false, 0, false, now, now
        );
        jdbcTemplate.update(
                "insert into users (id, organization_id, employee_id, email, password, role, enabled, is_organization_owner, token_version, mfa_enabled, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                employeeUserId, organizationId, employeeId, employeeEmail, passwordHash,
                "EMPLOYEE", true, false, 0, false, now, now
        );

        return new TestUsers(managerId, employeeId, managerUserId, employeeUserId, managerEmail, employeeEmail);
    }

    private String login(String email) throws Exception {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        String body = objectMapper.writeValueAsString(java.util.Map.of("email", email, "password", PASSWORD));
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

    private LocalDate nextWeekday() {
        LocalDate date = LocalDate.now().plusDays(1);
        while (date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            date = date.plusDays(1);
        }
        return date;
    }

    private void assertUnauthorized(HttpMethod method, String path, HttpEntity<?> request) {
        ResponseEntity<String> response = restTemplate.exchange(url(path), method, request, String.class);
        assertThat(response.getStatusCode().value()).isEqualTo(401);
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    private record TestUsers(
            UUID managerId,
            UUID employeeId,
            UUID managerUserId,
            UUID employeeUserId,
            String managerEmail,
            String employeeEmail
    ) {
    }

    private record MapRow(String status, UUID approvedBy) {
    }
}
