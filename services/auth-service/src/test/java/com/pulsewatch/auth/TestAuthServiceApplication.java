package com.pulsewatch.auth;

import org.springframework.boot.SpringApplication;

/**
 * Run the service locally against a Testcontainers PostgreSQL (no docker compose needed):
 * ./gradlew :services:auth-service:bootTestRun
 */
public class TestAuthServiceApplication {

    public static void main(String[] args) {
        SpringApplication.from(AuthServiceApplication::main).with(TestcontainersConfiguration.class).run(args);
    }
}