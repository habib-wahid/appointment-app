package com.salon.appointment_api;

import org.testcontainers.postgresql.PostgreSQLContainer;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;

/**
 * The PostgreSQL database for integration tests (ADR 0002). Import it into every test that
 * starts a Spring context with the database: {@code @Import(TestcontainersConfiguration.class)}.
 * Needs Docker. Flyway migrates the container on startup, exactly as in production.
 *
 * <p>H2 cannot stand in: it has no exclusion constraints, and BR1 depends on one.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

	@Bean
	@ServiceConnection
	PostgreSQLContainer postgresContainer() {
		return new PostgreSQLContainer("postgres:17");
	}

}
