package com.workpulse.leave;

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
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("dev")
class LeaveApiIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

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

    private void assertUnauthorized(HttpMethod method, String path, HttpEntity<?> request) {
        ResponseEntity<String> response = restTemplate.exchange(
                "http://localhost:" + port + path,
                method,
                request,
                String.class
        );

        assertThat(response.getStatusCode().value()).isEqualTo(401);
    }
}
