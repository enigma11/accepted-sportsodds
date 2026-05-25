package com.accepted.sportsoddsapi.integrationtest;

import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.jpa.hibernate.ddl-auto=create",
                "spring.jpa.physical-naming-strategy=org.hibernate.boot.model.naming.CamelCaseToUnderscoresNamingStrategy"
        }
)
@AutoConfigureMockMvc
// CRITICAL: NO @Testcontainers annotation here. We manage the lifecycle programmatically.
public abstract class BaseIntegrationTest {

    // Automatically maps credentials and dynamic ports into Spring's active Datasource
    @ServiceConnection
    protected static final PostgreSQLContainer<?> postgresContainer =
            new PostgreSQLContainer<>("postgres:15-alpine")
                    .withDatabaseName("match_db_test")
                    .withUsername("testuser")
                    .withPassword("testpass");

    static {
        // Manually start the container exactly ONCE when the classloader mounts the Base class.
        // It stays alive for the entire JVM testing session, perfectly aligning with Spring's cache.
        postgresContainer.start();
    }
}