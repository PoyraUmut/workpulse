package com.workpulse.attendance;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("dev")
class AttendanceApiIntegrationTest {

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
    void shouldAssignShiftAndCompleteEmployeeAttendanceThroughHttpAndDatabase() throws Exception {
        TestUsers users = createTestUsers();
        String managerToken = login(users.managerEmail());
        String employeeToken = login(users.employeeEmail());
        LocalDateTime shiftStart = LocalDateTime.now().plusMinutes(30).withSecond(0).withNano(0);
        LocalDate shiftDate = shiftStart.toLocalDate();
        LocalDateTime shiftEnd = shiftStart.plusHours(8);

        ResponseEntity<String> shiftResponse = restTemplate.exchange(
                url("/api/v1/shifts"),
                HttpMethod.POST,
                new HttpEntity<>(objectMapper.writeValueAsString(java.util.Map.of(
                        "name", "Integration Day Shift",
                        "description", "End-to-end shift assignment",
                        "startTime", shiftStart.toLocalTime().toString(),
                        "endTime", shiftEnd.toLocalTime().toString(),
                        "breakMinutes", 60
                )), bearerHeaders(managerToken)),
                String.class
        );

        assertThat(shiftResponse.getStatusCode().value()).isEqualTo(200);
        String shiftId = objectMapper.readTree(shiftResponse.getBody()).get("id").asText();

        ResponseEntity<String> assignmentResponse = restTemplate.exchange(
                url("/api/v1/shift-assignments"),
                HttpMethod.POST,
                new HttpEntity<>(objectMapper.writeValueAsString(java.util.Map.of(
                        "employeeId", users.employeeId(),
                        "shiftId", UUID.fromString(shiftId),
                        "startAt", shiftStart.toString(),
                        "endAt", shiftEnd.toString(),
                        "repeatDays", java.util.List.of(shiftDate.getDayOfWeek().name()),
                        "repeatUntil", shiftDate.plusWeeks(4).toString()
                )), bearerHeaders(managerToken)),
                String.class
        );

        assertThat(assignmentResponse.getStatusCode().value()).isEqualTo(200);
        JsonNode assignments = objectMapper.readTree(assignmentResponse.getBody());
        assertThat(assignments.isArray()).isTrue();
        assertThat(assignments.size()).isEqualTo(5);

        Integer persistedAssignment = jdbcTemplate.queryForObject(
                "select count(*) from shift_assignments where employee_id = ? and shift_id = ? and active = true",
                Integer.class,
                users.employeeId(),
                UUID.fromString(shiftId)
        );
        assertThat(persistedAssignment).isEqualTo(5);

        ResponseEntity<String> employeeSchedule = restTemplate.exchange(
                url("/api/v1/shift-assignments/mine?page=0&size=10"),
                HttpMethod.GET,
                new HttpEntity<>(bearerHeaders(employeeToken)),
                String.class
        );
        assertThat(employeeSchedule.getStatusCode().value()).isEqualTo(200);
        JsonNode employeeScheduleContent = objectMapper.readTree(employeeSchedule.getBody()).get("content");
        assertThat(employeeScheduleContent.size()).isEqualTo(5);

        ResponseEntity<String> checkIn = restTemplate.exchange(
                url("/api/v1/attendance/mine/check-in"),
                HttpMethod.POST,
                new HttpEntity<>(bearerHeaders(employeeToken)),
                String.class
        );
        assertThat(checkIn.getStatusCode().value()).isEqualTo(201);
        JsonNode checkInBody = objectMapper.readTree(checkIn.getBody());
        String attendanceId = checkInBody.get("id").asText();
        assertThat(checkInBody.hasNonNull("checkIn")).isTrue();
        assertThat(checkInBody.hasNonNull("checkOut")).isFalse();
        assertThat(checkInBody.get("scheduledStartAt").asText()).isEqualTo(shiftStart.toString());
        assertThat(checkInBody.get("scheduledEndAt").asText()).isEqualTo(shiftEnd.toString());

        ResponseEntity<String> checkOut = restTemplate.exchange(
                url("/api/v1/attendance/mine/check-out"),
                HttpMethod.POST,
                new HttpEntity<>(bearerHeaders(employeeToken)),
                String.class
        );
        assertThat(checkOut.getStatusCode().value()).isEqualTo(200);
        JsonNode checkOutBody = objectMapper.readTree(checkOut.getBody());
        assertThat(checkOutBody.get("id").asText()).isEqualTo(attendanceId);
        assertThat(checkOutBody.hasNonNull("checkOut")).isTrue();

        Integer persistedAttendance = jdbcTemplate.queryForObject(
                "select count(*) from attendances where id = ? and employee_id = ? and check_in is not null and check_out is not null",
                Integer.class,
                UUID.fromString(attendanceId),
                users.employeeId()
        );
        assertThat(persistedAttendance).isEqualTo(1);
    }

    private TestUsers createTestUsers() {
        UUID organizationId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();
        UUID departmentId = UUID.randomUUID();
        UUID managerId = UUID.randomUUID();
        UUID employeeId = UUID.randomUUID();
        UUID managerUserId = UUID.randomUUID();
        UUID employeeUserId = UUID.randomUUID();
        var now = java.sql.Timestamp.valueOf(LocalDateTime.now());
        String passwordHash = passwordEncoder.encode(PASSWORD);

        jdbcTemplate.update(
                "insert into organizations (id, name, email, phone, timezone, currency, status, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                organizationId, "Attendance API Test " + organizationId, "org-" + organizationId + "@example.test",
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
}
