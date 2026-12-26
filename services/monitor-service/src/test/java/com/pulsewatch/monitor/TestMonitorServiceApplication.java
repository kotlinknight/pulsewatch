package com.pulsewatch.monitor;

import org.springframework.boot.SpringApplication;

/**
 * Run the service locally against a Testcontainers PostgreSQL (no docker compose needed):
 * ./gradlew :services:monitor-service:bootTestRun
 */
public class TestMonitorServiceApplication {

    public static void main(String[] args) {
        SpringApplication.from(MonitorServiceApplication::main).with(TestcontainersConfiguration.class).run(args);
    }
}