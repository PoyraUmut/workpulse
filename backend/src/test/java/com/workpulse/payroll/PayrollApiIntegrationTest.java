package com.workpulse.payroll;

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
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("dev")
class PayrollApiIntegrationTest {

    private static final String PASSWORD = "Integration-test-password-2026";
    private static final LocalDate PAYROLL_PERIOD = LocalDate.of(2026, 11, 1);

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
    void shouldCreateApprovePayAndExposeEmployeePayslipThroughHttpAndDatabase() throws Exception {
        TestUsers users = createTestUsers();
        User adminUser = org.mockito.Mockito.mock(User.class);
        Organization adminOrganization = org.mockito.Mockito.mock(Organization.class);
        org.mockito.Mockito.when(adminUser.getId()).thenReturn(users.adminUserId());
        org.mockito.Mockito.when(adminUser.getOrganization()).thenReturn(adminOrganization);
        org.mockito.Mockito.when(adminOrganization.getId()).thenReturn(users.organizationId());
        org.mockito.Mockito.when(adminUser.getRole()).thenReturn(UserRole.ADMIN);
        org.mockito.Mockito.when(adminUser.getTokenVersion()).thenReturn(0);
        org.mockito.Mockito.when(adminUser.getEmail()).thenReturn(users.adminEmail());
        String adminToken = jwtService.generateToken(adminUser);
        String employeeToken = login(users.employeeEmail());
        LocalDate overtimeWorkDate = PAYROLL_PERIOD.plusDays(5);
        LocalDateTime attendanceTimestamp = LocalDateTime.now();
        UUID attendanceId = UUID.randomUUID();
        jdbcTemplate.update(
                "insert into attendances (id, employee_id, work_date, check_in, check_out, scheduled_start_at, scheduled_end_at, scheduled_break_minutes, working_minutes, overtime_minutes, status, overtime_approval_status, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                attendanceId,
                users.employeeId(),
                overtimeWorkDate,
                overtimeWorkDate.atTime(9, 0),
                overtimeWorkDate.atTime(18, 0),
                overtimeWorkDate.atTime(9, 0),
                overtimeWorkDate.atTime(17, 0),
                0,
                540,
                60,
                "PRESENT",
                "PENDING",
                attendanceTimestamp,
                attendanceTimestamp
        );

        ResponseEntity<String> correctionSubmission = restTemplate.exchange(
                url("/api/v1/attendance-corrections"),
                HttpMethod.POST,
                new HttpEntity<>(objectMapper.writeValueAsString(java.util.Map.of(
                        "attendanceId", attendanceId,
                        "requestedCheckIn", overtimeWorkDate.atTime(9, 0).toString(),
                        "requestedCheckOut", overtimeWorkDate.atTime(19, 30).toString(),
                        "reason", "Integration test correction for missed checkout"
                )), bearerHeaders(employeeToken)),
                String.class
        );
        assertThat(correctionSubmission.getStatusCode().value()).isEqualTo(200);
        JsonNode correctionRequest = objectMapper.readTree(correctionSubmission.getBody());
        String correctionId = correctionRequest.get("id").asText();
        assertThat(correctionRequest.get("status").asText()).isEqualTo("PENDING");

        ResponseEntity<String> correctionApproval = restTemplate.exchange(
                url("/api/v1/attendance-corrections/" + correctionId + "/approve"),
                HttpMethod.POST,
                new HttpEntity<>(bearerHeaders(adminToken)),
                String.class
        );
        assertThat(correctionApproval.getStatusCode().value()).isEqualTo(200);
        assertThat(objectMapper.readTree(correctionApproval.getBody()).get("status").asText()).isEqualTo("APPROVED");

        Integer correctedWorkingMinutes = jdbcTemplate.queryForObject(
                "select working_minutes from attendances where id = ?",
                Integer.class,
                attendanceId
        );
        Integer correctedOvertimeMinutes = jdbcTemplate.queryForObject(
                "select overtime_minutes from attendances where id = ?",
                Integer.class,
                attendanceId
        );
        String correctionOvertimeStatus = jdbcTemplate.queryForObject(
                "select overtime_approval_status from attendances where id = ?",
                String.class,
                attendanceId
        );
        assertThat(correctedWorkingMinutes).isEqualTo(630);
        assertThat(correctedOvertimeMinutes).isEqualTo(150);
        assertThat(correctionOvertimeStatus).isEqualTo("PENDING");

        ResponseEntity<String> overtimeApproval = restTemplate.exchange(
                url("/api/v1/attendance/" + attendanceId + "/overtime/approve"),
                HttpMethod.POST,
                new HttpEntity<>(bearerHeaders(adminToken)),
                String.class
        );
        assertThat(overtimeApproval.getStatusCode().value()).isEqualTo(200);
        assertThat(objectMapper.readTree(overtimeApproval.getBody()).get("overtimeApprovalStatus").asText()).isEqualTo("APPROVED");

        ResponseEntity<String> creation = restTemplate.exchange(
                url("/api/v1/payrolls"),
                HttpMethod.POST,
                new HttpEntity<>(objectMapper.writeValueAsString(java.util.Map.of(
                        "employeeId", users.employeeId(),
                        "workedDays", 30,
                        "payrollPeriod", PAYROLL_PERIOD.toString(),
                        "baseSalary", new BigDecimal("50000.00"),
                        "overtimePayment", BigDecimal.ZERO,
                        "bonus", BigDecimal.ZERO,
                        "mealAllowance", BigDecimal.ZERO,
                        "transportAllowance", BigDecimal.ZERO,
                        "deduction", BigDecimal.ZERO
                )), bearerHeaders(adminToken)),
                String.class
        );

        assertThat(creation.getStatusCode().value()).isEqualTo(201);
        JsonNode createdPayroll = objectMapper.readTree(creation.getBody());
        String payrollId = createdPayroll.get("id").asText();
        assertThat(createdPayroll.get("status").asText()).isEqualTo("PENDING");
        assertThat(createdPayroll.get("grossSalary").decimalValue()).isPositive();
        assertThat(createdPayroll.get("netSalary").decimalValue()).isPositive();
        assertThat(createdPayroll.hasNonNull("statutory")).isTrue();

        Integer snapshotCount = jdbcTemplate.queryForObject(
                "select count(*) from payroll_statutory_snapshots where payroll_id = ?",
                Integer.class,
                UUID.fromString(payrollId)
        );
        assertThat(snapshotCount).isEqualTo(1);
        Integer approvedOvertimeMinutes = jdbcTemplate.queryForObject(
                "select approved_overtime_minutes from payrolls where id = ?",
                Integer.class,
                UUID.fromString(payrollId)
        );
        assertThat(approvedOvertimeMinutes).isEqualTo(150);

        ResponseEntity<String> approval = restTemplate.exchange(
                url("/api/v1/payrolls/" + payrollId + "/approve"),
                HttpMethod.POST,
                new HttpEntity<>(bearerHeaders(adminToken)),
                String.class
        );
        assertThat(approval.getStatusCode().value()).isEqualTo(200);
        assertThat(objectMapper.readTree(approval.getBody()).get("status").asText()).isEqualTo("APPROVED");

        ResponseEntity<String> payment = restTemplate.exchange(
                url("/api/v1/payrolls/" + payrollId + "/pay"),
                HttpMethod.POST,
                new HttpEntity<>(bearerHeaders(adminToken)),
                String.class
        );
        assertThat(payment.getStatusCode().value()).isEqualTo(200);
        assertThat(objectMapper.readTree(payment.getBody()).get("status").asText()).isEqualTo("PAID");

        ResponseEntity<String> periodClose = restTemplate.exchange(
                url("/api/v1/payrolls/periods/2026/11/close"),
                HttpMethod.POST,
                new HttpEntity<>(bearerHeaders(adminToken)),
                String.class
        );
        assertThat(periodClose.getStatusCode().value()).isEqualTo(200);
        assertThat(objectMapper.readTree(periodClose.getBody()).get("status").asText()).isEqualTo("CLOSED");

        String persistedPeriodStatus = jdbcTemplate.queryForObject(
                "select status from payroll_periods where organization_id = ? and period_year = 2026 and period_month = 11",
                String.class,
                users.organizationId()
        );
        assertThat(persistedPeriodStatus).isEqualTo("CLOSED");

        ResponseEntity<String> employeePayslips = restTemplate.exchange(
                url("/api/v1/payrolls/mine"),
                HttpMethod.GET,
                new HttpEntity<>(bearerHeaders(employeeToken)),
                String.class
        );
        assertThat(employeePayslips.getStatusCode().value()).isEqualTo(200);
        JsonNode content = objectMapper.readTree(employeePayslips.getBody()).get("content");
        assertThat(content.isArray()).isTrue();
        assertThat(content.toString()).contains(payrollId);

        String persistedStatus = jdbcTemplate.queryForObject(
                "select status from payrolls where id = ? and employee_id = ?",
                String.class,
                UUID.fromString(payrollId),
                users.employeeId()
        );
        assertThat(persistedStatus).isEqualTo("PAID");
    }

    private TestUsers createTestUsers() {
        UUID organizationId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();
        UUID departmentId = UUID.randomUUID();
        UUID employeeId = UUID.randomUUID();
        UUID adminUserId = UUID.randomUUID();
        UUID employeeUserId = UUID.randomUUID();
        var now = java.sql.Timestamp.valueOf(LocalDateTime.now());
        String passwordHash = passwordEncoder.encode(PASSWORD);

        jdbcTemplate.update(
                "insert into organizations (id, name, email, phone, timezone, currency, status, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                organizationId, "Payroll API Test " + organizationId, "org-" + organizationId + "@example.test",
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
                employeeId, organizationId, departmentId, branchId, null, "Payroll", "Employee",
                "employee-" + employeeId + "@example.test", "+900000000001", "Employee",
                LocalDate.now().minusYears(2), new BigDecimal("50000.00"), "ACTIVE", false, false, now, now
        );

        String adminEmail = "admin-" + organizationId + "@example.test";
        String employeeEmail = "employee-" + employeeId + "@example.test";
        jdbcTemplate.update(
                "insert into users (id, organization_id, employee_id, email, password, role, enabled, is_organization_owner, token_version, mfa_enabled, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                adminUserId, organizationId, null, adminEmail, passwordHash,
                "ADMIN", true, false, 0, true, now, now
        );
        jdbcTemplate.update(
                "insert into users (id, organization_id, employee_id, email, password, role, enabled, is_organization_owner, token_version, mfa_enabled, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                employeeUserId, organizationId, employeeId, employeeEmail, passwordHash,
                "EMPLOYEE", true, false, 0, false, now, now
        );

        return new TestUsers(organizationId, employeeId, adminUserId, adminEmail, employeeEmail);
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

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    private record TestUsers(UUID organizationId, UUID employeeId, UUID adminUserId, String adminEmail, String employeeEmail) {
    }
}
