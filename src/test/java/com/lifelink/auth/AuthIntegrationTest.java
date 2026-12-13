package com.lifelink.auth;

import com.lifelink.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuthIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private org.springframework.boot.test.web.client.TestRestTemplate restTemplate;

    @Test
    void registerDonorThenLoginSucceeds() {
        Map<String, Object> registerBody = Map.of(
                "email", "auth-it-donor@example.com",
                "password", "DonorPass123",
                "fullName", "Auth IT Donor",
                "phone", "1234567890",
                "bloodGroup", "O+",
                "latitude", 12.9716,
                "longitude", 77.5946
        );
        ResponseEntity<Map> registerResponse = restTemplate.postForEntity(
                "/api/v1/auth/register/donor", registerBody, Map.class);
        assertThat(registerResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        ResponseEntity<Map> loginResponse = restTemplate.postForEntity(
                "/api/v1/auth/login",
                Map.of("email", "auth-it-donor@example.com", "password", "DonorPass123"),
                Map.class);
        assertThat(loginResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(loginResponse.getBody()).containsEntry("role", "DONOR");
        assertThat(loginResponse.getBody().get("accessToken")).isNotNull();
    }

    @Test
    void registeringTheSameEmailTwiceConflicts() {
        Map<String, Object> registerBody = Map.of(
                "email", "auth-it-dup@example.com",
                "password", "DonorPass123",
                "fullName", "Dup Donor",
                "phone", "1234567890",
                "bloodGroup", "O+",
                "latitude", 12.9716,
                "longitude", 77.5946
        );
        restTemplate.postForEntity("/api/v1/auth/register/donor", registerBody, Map.class);

        assertThatThrownBy(() -> restTemplate.getRestTemplate()
                .postForEntity(restTemplate.getRootUri() + "/api/v1/auth/register/donor", registerBody, Map.class))
                .isInstanceOf(HttpClientErrorException.Conflict.class);
    }

    @Test
    void loginWithWrongPasswordIsUnauthorized() {
        Map<String, Object> registerBody = Map.of(
                "email", "auth-it-wrongpass@example.com",
                "password", "DonorPass123",
                "fullName", "Wrong Pass Donor",
                "phone", "1234567890",
                "bloodGroup", "O+",
                "latitude", 12.9716,
                "longitude", 77.5946
        );
        restTemplate.postForEntity("/api/v1/auth/register/donor", registerBody, Map.class);

        assertThatThrownBy(() -> restTemplate.getRestTemplate().postForEntity(
                restTemplate.getRootUri() + "/api/v1/auth/login",
                Map.of("email", "auth-it-wrongpass@example.com", "password", "NotThePassword"),
                Map.class))
                .isInstanceOf(HttpClientErrorException.Unauthorized.class);
    }

    @Test
    void meReturnsTheAuthenticatedUsersOwnIdentity() {
        Map<String, Object> registerBody = Map.of(
                "email", "auth-it-me@example.com",
                "password", "DonorPass123",
                "fullName", "Me Donor",
                "phone", "1234567890",
                "bloodGroup", "O+",
                "latitude", 12.9716,
                "longitude", 77.5946
        );
        restTemplate.postForEntity("/api/v1/auth/register/donor", registerBody, Map.class);

        Map<String, Object> login = restTemplate.postForObject(
                "/api/v1/auth/login",
                Map.of("email", "auth-it-me@example.com", "password", "DonorPass123"),
                Map.class);
        String token = (String) login.get("accessToken");

        org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
        headers.setBearerAuth(token);
        ResponseEntity<Map> meResponse = restTemplate.exchange(
                "/api/v1/users/me", org.springframework.http.HttpMethod.GET,
                new org.springframework.http.HttpEntity<>(headers), Map.class);

        assertThat(meResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(meResponse.getBody()).containsEntry("email", "auth-it-me@example.com");
        assertThat(meResponse.getBody()).containsEntry("role", "DONOR");
    }
}
