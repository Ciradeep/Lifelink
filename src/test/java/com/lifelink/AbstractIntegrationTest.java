package com.lifelink;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Base for every integration test: a real MySQL in a container (not H2) so
 * Flyway runs the actual production migrations and JPA behaves the same way
 * it would against the real database. The container is a static field in
 * this shared base class, so Testcontainers' singleton-container pattern
 * applies: it starts once and is reused by every test class that extends
 * this one, instead of once per class.
 */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class AbstractIntegrationTest {

    @Container
    @ServiceConnection
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.4");
}
