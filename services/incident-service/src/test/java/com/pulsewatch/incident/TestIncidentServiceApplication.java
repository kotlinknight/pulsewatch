package com.pulsewatch.incident;

import org.springframework.boot.SpringApplication;

/**
 * Run the service locally against a Testcontainers PostgreSQL (no docker compose needed):
 * ./gradlew :services:incident-service:bootTestRun
 */
public class TestIncidentServiceApplication {

    public static void main(String[] args) {
        SpringApplication.from(IncidentServiceApplication::main).with(TestcontainersConfiguration.class).run(args);
    }
}