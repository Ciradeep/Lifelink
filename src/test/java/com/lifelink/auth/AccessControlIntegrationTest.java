package com.lifelink.auth;

import com.lifelink.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Role-based access control: every role boundary the spec lists a path matcher for. */
class AccessControlIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    private String loginAndGetToken(String email, String password) {
        Map<String, Object> login = restTemplate.postForObject(
                "/api/v1/auth/login", Map.of("email", email, "password", password), Map.class);
        return (String) login.get("accessToken");
    }

    private HttpEntity<Void> bearer(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return new HttpEntity<>(headers);
    }

    @Test
    void noTokenIsRejectedOnAProtectedEndpoint() {
        ResponseEntity<Map> response = restTemplate.getForEntity("/api/v1/users/me", Map.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void donorCannotAccessHospitalOrAdminEndpoints() {
        restTemplate.postForEntity("/api/v1/auth/register/donor", Map.of(
                "email", "ac-it-donor@example.com", "password", "DonorPass123",
                "fullName", "AC Donor", "phone", "1234567890", "bloodGroup", "O+",
                "latitude", 12.9716, "longitude", 77.5946
        ), Map.class);
        String donorToken = loginAndGetToken("ac-it-donor@example.com", "DonorPass123");

        ResponseEntity<Map> hospitalAttempt = restTemplate.exchange(
                "/api/v1/hospitals/me", HttpMethod.GET, bearer(donorToken), Map.class);
        assertThat(hospitalAttempt.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        ResponseEntity<Map> adminAttempt = restTemplate.exchange(
                "/api/v1/admin/stats", HttpMethod.GET, bearer(donorToken), Map.class);
        assertThat(adminAttempt.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void hospitalCannotAccessDonorOrAdminEndpoints() {
        restTemplate.postForEntity("/api/v1/auth/register/hospital", Map.of(
                "email", "ac-it-hosp@example.com", "password", "HospPass123",
                "name", "AC Hospital", "address", "Addr", "phone", "1234567890",
                "latitude", 12.9716, "longitude", 77.5946, "licenseNo", "LIC-AC"
        ), Map.class);
        String hospitalToken = loginAndGetToken("ac-it-hosp@example.com", "HospPass123");

        ResponseEntity<Map> donorAttempt = restTemplate.exchange(
                "/api/v1/donors/me", HttpMethod.GET, bearer(hospitalToken), Map.class);
        assertThat(donorAttempt.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        ResponseEntity<Map> adminAttempt = restTemplate.exchange(
                "/api/v1/admin/stats", HttpMethod.GET, bearer(hospitalToken), Map.class);
        assertThat(adminAttempt.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void anUnapprovedHospitalCannotRaiseARequest() {
        restTemplate.postForEntity("/api/v1/auth/register/hospital", Map.of(
                "email", "ac-it-pending@example.com", "password", "HospPass123",
                "name", "Pending Hospital", "address", "Addr", "phone", "1234567890",
                "latitude", 12.9716, "longitude", 77.5946, "licenseNo", "LIC-PENDING"
        ), Map.class);
        String hospitalToken = loginAndGetToken("ac-it-pending@example.com", "HospPass123");

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(hospitalToken);
        HttpEntity<Map<String, Object>> requestBody = new HttpEntity<>(
                Map.of("bloodGroup", "O+", "unitsNeeded", 1), headers);

        ResponseEntity<Map> response = restTemplate.exchange(
                "/api/v1/requests", HttpMethod.POST, requestBody, Map.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void adminCredentialsFromAdminSeederCanAccessAdminEndpoints() {
        // app.admin.email/password in src/test/resources/application.yml seed this account on startup.
        String adminToken = loginAndGetToken("admin@lifelink.test", "TestAdminPass123!");

        ResponseEntity<Map> response = restTemplate.exchange(
                "/api/v1/admin/stats", HttpMethod.GET, bearer(adminToken), Map.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsKey("totalDonors");
    }
}
