package com.workpulse.employee;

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

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("dev")
class EmployeeLifecycleApiIntegrationTest {

    private static final String PASSWORD = "Integration-test-password-2026";
    private static final Pattern INVITATION_TOKEN = Pattern.compile("\\?token=([a-f0-9-]+)");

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
    void shouldCreateInviteActivateOffboardAndRehireEmployeeThroughHttpAndDatabase() throws Exception {
        TestOrganization organization = createTestOrganization();
        User adminUser = org.mockito.Mockito.mock(User.class);
        Organization adminOrganization = org.mockito.Mockito.mock(Organization.class);
        org.mockito.Mockito.when(adminUser.getId()).thenReturn(organization.adminUserId());
        org.mockito.Mockito.when(adminUser.getOrganization()).thenReturn(adminOrganization);
        org.mockito.Mockito.when(adminOrganization.getId()).thenReturn(organization.organizationId());
        org.mockito.Mockito.when(adminUser.getRole()).thenReturn(UserRole.ADMIN);
        org.mockito.Mockito.when(adminUser.getTokenVersion()).thenReturn(0);
        org.mockito.Mockito.when(adminUser.getEmail()).thenReturn(organization.adminEmail());
        String adminToken = jwtService.generateToken(adminUser);
        LocalDate today = LocalDate.now(ZoneId.of("Europe/Istanbul"));
        LocalDate firstHireDate = today.minusYears(2);
        LocalDate terminationDate = today.minusDays(1);

        ResponseEntity<String> createResponse = restTemplate.exchange(
                url("/api/v1/employees"),
                HttpMethod.POST,
                new HttpEntity<>(objectMapper.writeValueAsString(Map.of(
                        "firstName", "Integration",
                        "lastName", "Employee",
                        "email", organization.employeeEmail(),
                        "phone", "+900000000003",
                        "jobTitle", "Developer",
                        "hireDate", firstHireDate.toString(),
                        "salary", 35000,
                        "departmentId", organization.departmentId(),
                        "branchId", organization.branchId(),
                        "isManager", false,
                        "workMode", "STANDARD"
                )), bearerHeaders(adminToken)),
                String.class
        );

        assertThat(createResponse.getStatusCode().value()).isEqualTo(201);
        UUID employeeId = UUID.fromString(objectMapper.readTree(createResponse.getBody()).get("id").asText());
        assertThat(objectMapper.readTree(createResponse.getBody()).get("workMode").asText()).isEqualTo("STANDARD");
        assertThat(jdbcTemplate.queryForObject(
                "select work_mode from employees where id = ?",
                String.class,
                employeeId
        )).isEqualTo("STANDARD");

        Integer persistedEmployment = jdbcTemplate.queryForObject(
                "select count(*) from employee_employment_periods where employee_id = ? and organization_id = ? and start_date = ? and is_current = true",
                Integer.class,
                employeeId,
                organization.organizationId(),
                firstHireDate
        );
        assertThat(persistedEmployment).isEqualTo(1);

        String firstInvitationToken = latestInvitationToken(organization.employeeEmail());
        ResponseEntity<String> firstActivation = activate(firstInvitationToken);
        assertThat(firstActivation.getStatusCode().value()).isEqualTo(204);

        UUID userId = jdbcTemplate.queryForObject(
                "select id from users where employee_id = ? and organization_id = ? and enabled = true",
                UUID.class,
                employeeId,
                organization.organizationId()
        );

        ResponseEntity<String> offboardResponse = restTemplate.exchange(
                url("/api/v1/employees/" + employeeId + "/offboard"),
                HttpMethod.PATCH,
                new HttpEntity<>(objectMapper.writeValueAsString(Map.of(
                        "endDate", terminationDate.toString(),
                        "reason", "Integration test"
                )), bearerHeaders(adminToken)),
                String.class
        );

        assertThat(offboardResponse.getStatusCode().value()).isEqualTo(204);
        Integer disabledUserCount = jdbcTemplate.queryForObject(
                "select count(*) from users where id = ? and enabled = false",
                Integer.class,
                userId
        );
        assertThat(disabledUserCount).isEqualTo(1);

        ResponseEntity<String> rehireResponse = restTemplate.exchange(
                url("/api/v1/employees/" + employeeId + "/rehire"),
                HttpMethod.POST,
                new HttpEntity<>(objectMapper.writeValueAsString(Map.of(
                        "hireDate", today.toString(),
                        "salary", 42000,
                        "departmentId", organization.departmentId(),
                        "branchId", organization.branchId(),
                        "isManager", false
                )), bearerHeaders(adminToken)),
                String.class
        );

        assertThat(rehireResponse.getStatusCode().value()).isEqualTo(200);
        assertThat(objectMapper.readTree(rehireResponse.getBody()).get("status").asText()).isEqualTo("ACTIVE");

        String rehireInvitationToken = latestInvitationToken(organization.employeeEmail());
        ResponseEntity<String> rehireActivation = activate(rehireInvitationToken);
        assertThat(rehireActivation.getStatusCode().value()).isEqualTo(204);

        Integer employmentPeriodCount = jdbcTemplate.queryForObject(
                "select count(*) from employee_employment_periods where employee_id = ? and organization_id = ?",
                Integer.class,
                employeeId,
                organization.organizationId()
        );
        Integer currentEmploymentPeriodCount = jdbcTemplate.queryForObject(
                "select count(*) from employee_employment_periods where employee_id = ? and organization_id = ? and is_current = true and start_date = ?",
                Integer.class,
                employeeId,
                organization.organizationId(),
                today
        );
        Integer reactivatedUserCount = jdbcTemplate.queryForObject(
                "select count(*) from users where id = ? and employee_id = ? and enabled = true and token_version = 2",
                Integer.class,
                userId,
                employeeId
        );
        LocalDate persistedTerminationDate = jdbcTemplate.queryForObject(
                "select end_date from employee_employment_periods where employee_id = ? and start_date = ?",
                LocalDate.class,
                employeeId,
                firstHireDate
        );

        var persistedEmploymentPeriods = jdbcTemplate.query(
                "select start_date || ':' || is_current from employee_employment_periods where employee_id = ? and organization_id = ? order by start_date",
                (resultSet, rowNumber) -> resultSet.getString(1),
                employeeId,
                organization.organizationId()
        );

        assertThat(employmentPeriodCount).isEqualTo(2);
        assertThat(currentEmploymentPeriodCount)
                .withFailMessage("Expected one current employment period starting %s, but persisted periods were %s", today, persistedEmploymentPeriods)
                .isEqualTo(1);
        assertThat(reactivatedUserCount).isEqualTo(1);
        assertThat(persistedTerminationDate).isEqualTo(terminationDate);
    }

    private TestOrganization createTestOrganization() {
        UUID organizationId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();
        UUID departmentId = UUID.randomUUID();
        UUID adminUserId = UUID.randomUUID();
        String adminEmail = "admin-" + organizationId + "@example.test";
        String employeeEmail = "employee-" + organizationId + "@example.test";
        var now = java.sql.Timestamp.valueOf(java.time.LocalDateTime.now());

        jdbcTemplate.update(
                "insert into organizations (id, name, email, phone, timezone, currency, status, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                organizationId, "Employee Lifecycle Test " + organizationId, "org-" + organizationId + "@example.test",
                "+900000000000", "Europe/Istanbul", "TRY", "ACTIVE", now, now
        );
        jdbcTemplate.update(
                "insert into branches (id, organization_id, name, status, created_at, updated_at) values (?, ?, ?, ?, ?, ?)",
                branchId, organizationId, "Lifecycle Branch", "ACTIVE", now, now
        );
        jdbcTemplate.update(
                "insert into departments (id, organization_id, name, status, created_at, updated_at) values (?, ?, ?, ?, ?, ?)",
                departmentId, organizationId, "Lifecycle Department", "ACTIVE", now, now
        );
        jdbcTemplate.update(
                "insert into users (id, organization_id, employee_id, email, password, role, enabled, is_organization_owner, token_version, mfa_enabled, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                adminUserId, organizationId, null, adminEmail, passwordEncoder.encode(PASSWORD),
                "ADMIN", true, false, 0, true, now, now
        );

        return new TestOrganization(organizationId, branchId, departmentId, adminUserId, adminEmail, employeeEmail);
    }

    private String latestInvitationToken(String email) {
        String body = jdbcTemplate.queryForObject(
                "select body from email_outbox where recipient = ? order by created_at desc limit 1",
                String.class,
                email
        );
        Matcher matcher = INVITATION_TOKEN.matcher(body);
        assertThat(matcher.find()).isTrue();
        return matcher.group(1);
    }

    private ResponseEntity<String> activate(String token) throws Exception {
        return restTemplate.postForEntity(
                url("/api/v1/invitations/activate"),
                new HttpEntity<>(objectMapper.writeValueAsString(Map.of(
                        "token", token,
                        "password", "New-employee-password-2026"
                )), jsonHeaders()),
                String.class
        );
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

    private record TestOrganization(
            UUID organizationId,
            UUID branchId,
            UUID departmentId,
            UUID adminUserId,
            String adminEmail,
            String employeeEmail
    ) {
    }
}
