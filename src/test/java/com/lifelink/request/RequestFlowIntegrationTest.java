package com.lifelink.request;

import com.lifelink.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** The full happy path: raise a request, get matched, respond, see the response, close it. */
class RequestFlowIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    private String loginAndGetToken(String email, String password) {
        Map<String, Object> login = restTemplate.postForObject(
                "/api/v1/auth/login", Map.of("email", email, "password", password), Map.class);
        return (String) login.get("accessToken");
    }

    private HttpHeaders bearerHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return headers;
    }

    @Test
    void hospitalRaisesRequestDonorRespondsHospitalSeesItAndCloses() {
        // A compatible, nearby donor.
        restTemplate.postForEntity("/api/v1/auth/register/donor", Map.of(
                "email", "flow-it-donor@example.com", "password", "DonorPass123",
                "fullName", "Flow Donor", "phone", "1234567890", "bloodGroup", "O+",
                "latitude", 12.9716, "longitude", 77.5946
        ), Map.class);
        String donorToken = loginAndGetToken("flow-it-donor@example.com", "DonorPass123");

        // A hospital, approved by the seeded admin before it can raise anything.
        restTemplate.postForEntity("/api/v1/auth/register/hospital", Map.of(
                "email", "flow-it-hosp@example.com", "password", "HospPass123",
                "name", "Flow Hospital", "address", "Addr", "phone", "1234567890",
                "latitude", 12.9716, "longitude", 77.5946, "licenseNo", "LIC-FLOW"
        ), Map.class);
        String hospitalToken = loginAndGetToken("flow-it-hosp@example.com", "HospPass123");

        String adminToken = loginAndGetToken("admin@lifelink.test", "TestAdminPass123!");
        HttpHeaders hospitalAuth = bearerHeaders(hospitalToken);
        Map<String, Object> hospitalProfile = restTemplate.exchange(
                "/api/v1/hospitals/me", HttpMethod.GET, new HttpEntity<>(hospitalAuth), Map.class).getBody();
        Object hospitalId = hospitalProfile.get("id");
        restTemplate.exchange("/api/v1/admin/hospitals/" + hospitalId + "/approve", HttpMethod.PATCH,
                new HttpEntity<>(bearerHeaders(adminToken)), Map.class);

        // Hospital raises a matching request.
        ResponseEntity<Map> createResponse = restTemplate.exchange(
                "/api/v1/requests", HttpMethod.POST,
                new HttpEntity<>(Map.of("bloodGroup", "O+", "unitsNeeded", 1, "radiusKm", 10), hospitalAuth),
                Map.class);
        assertThat(createResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Object requestId = createResponse.getBody().get("id");

        // Donor sees it as an alert.
        HttpHeaders donorAuth = bearerHeaders(donorToken);
        ResponseEntity<Map> alertsPage = restTemplate.exchange(
                "/api/v1/donors/me/alerts?status=OPEN", HttpMethod.GET, new HttpEntity<>(donorAuth), Map.class);
        List<Map<String, Object>> alerts = (List<Map<String, Object>>) alertsPage.getBody().get("content");
        Map<String, Object> alertForThisRequest = alerts.stream()
                .filter(a -> requestId.toString().equals(a.get("requestId").toString()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Expected an alert for request " + requestId));
        Object alertId = alertForThisRequest.get("alertId");

        // Donor accepts.
        ResponseEntity<Map> respondResponse = restTemplate.exchange(
                "/api/v1/alerts/" + alertId + "/respond", HttpMethod.POST,
                new HttpEntity<>(Map.of("decision", "ACCEPTED"), donorAuth), Map.class);
        assertThat(respondResponse.getStatusCode()).isEqualTo(HttpStatus.OK);

        // Hospital sees the response, phone included because it was accepted.
        ResponseEntity<Map> responsesPage = restTemplate.exchange(
                "/api/v1/requests/" + requestId + "/responses", HttpMethod.GET,
                new HttpEntity<>(hospitalAuth), Map.class);
        List<Map<String, Object>> responses = (List<Map<String, Object>>) responsesPage.getBody().get("content");
        assertThat(responses).hasSize(1);
        assertThat(responses.get(0)).containsEntry("decision", "ACCEPTED");
        assertThat(responses.get(0).get("donorPhone")).isEqualTo("1234567890");

        // A second response to the same request from the same donor is rejected.
        ResponseEntity<Map> duplicateResponse = restTemplate.exchange(
                "/api/v1/alerts/" + alertId + "/respond", HttpMethod.POST,
                new HttpEntity<>(Map.of("decision", "DECLINED"), donorAuth), Map.class);
        assertThat(duplicateResponse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // Hospital closes the request.
        ResponseEntity<Map> closeResponse = restTemplate.exchange(
                "/api/v1/requests/" + requestId + "/close", HttpMethod.PATCH,
                new HttpEntity<>(Map.of("status", "FULFILLED"), hospitalAuth), Map.class);
        assertThat(closeResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(closeResponse.getBody()).containsEntry("status", "FULFILLED");

        // Closing an already-closed request conflicts.
        ResponseEntity<Map> secondCloseResponse = restTemplate.exchange(
                "/api/v1/requests/" + requestId + "/close", HttpMethod.PATCH,
                new HttpEntity<>(Map.of("status", "CANCELLED"), hospitalAuth), Map.class);
        assertThat(secondCloseResponse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void anIncompatibleOrOutOfRangeDonorIsNeverAlerted() {
        // AB- donor far away - incompatible with an O+ request AND out of its radius either way.
        restTemplate.postForEntity("/api/v1/auth/register/donor", Map.of(
                "email", "flow-it-nomatch@example.com", "password", "DonorPass123",
                "fullName", "No Match Donor", "phone", "1234567890", "bloodGroup", "AB-",
                "latitude", 40.0, "longitude", 40.0
        ), Map.class);
        String donorToken = loginAndGetToken("flow-it-nomatch@example.com", "DonorPass123");

        restTemplate.postForEntity("/api/v1/auth/register/hospital", Map.of(
                "email", "flow-it-hosp2@example.com", "password", "HospPass123",
                "name", "Flow Hospital 2", "address", "Addr", "phone", "1234567890",
                "latitude", 12.9716, "longitude", 77.5946, "licenseNo", "LIC-FLOW2"
        ), Map.class);
        String hospitalToken = loginAndGetToken("flow-it-hosp2@example.com", "HospPass123");
        String adminToken = loginAndGetToken("admin@lifelink.test", "TestAdminPass123!");

        HttpHeaders hospitalAuth = bearerHeaders(hospitalToken);
        Map<String, Object> hospitalProfile = restTemplate.exchange(
                "/api/v1/hospitals/me", HttpMethod.GET, new HttpEntity<>(hospitalAuth), Map.class).getBody();
        restTemplate.exchange("/api/v1/admin/hospitals/" + hospitalProfile.get("id") + "/approve",
                HttpMethod.PATCH, new HttpEntity<>(bearerHeaders(adminToken)), Map.class);

        ResponseEntity<Map> createResponse = restTemplate.exchange(
                "/api/v1/requests", HttpMethod.POST,
                new HttpEntity<>(Map.of("bloodGroup", "O+", "unitsNeeded", 1, "radiusKm", 10), hospitalAuth),
                Map.class);
        Object requestId = createResponse.getBody().get("id");

        HttpHeaders donorAuth = bearerHeaders(donorToken);
        ResponseEntity<Map> alertsPage = restTemplate.exchange(
                "/api/v1/donors/me/alerts?status=OPEN", HttpMethod.GET, new HttpEntity<>(donorAuth), Map.class);
        List<Map<String, Object>> alerts = (List<Map<String, Object>>) alertsPage.getBody().get("content");
        boolean hasAlertForThisRequest = alerts.stream()
                .anyMatch(a -> requestId.toString().equals(a.get("requestId").toString()));

        assertThat(hasAlertForThisRequest).isFalse();
    }
}
