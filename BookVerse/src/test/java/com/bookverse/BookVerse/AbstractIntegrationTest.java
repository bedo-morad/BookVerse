package com.bookverse.BookVerse;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Base class for integration tests running against a real PostgreSQL database.
 * <p>
 * The container is a JVM-wide singleton started once, so every test class (and the
 * cached Spring context) sees the same JDBC URL. Datasource properties from
 * {@code application-dev.yml} are overridden to point at the container, so no
 * locally running database is required.
 * <p>
 * If Docker is not available at the default socket
 * ({@code /var/run/docker.sock}) — for example when it is served by Podman —
 * point Testcontainers at the right socket via the {@code DOCKER_HOST} environment
 * variable or a {@code docker.host} entry in {@code ~/.testcontainers.properties}.
 */
@SpringBootTest
public abstract class AbstractIntegrationTest {

    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine");

    static {
        POSTGRES.start();
        Runtime.getRuntime().addShutdownHook(new Thread(POSTGRES::stop));
    }

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }
}
