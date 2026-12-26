// Shared conventions for every PulseWatch Spring Boot microservice.
// Apply in a service with:  plugins { id("pulsewatch.spring-service") }
plugins {
    java
    id("org.springframework.boot")
    id("io.spring.dependency-management")
}

group = "com.pulsewatch"
version = "0.0.1-SNAPSHOT"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    // Web + operational endpoints (health probes, metrics)
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    runtimeOnly("io.micrometer:micrometer-registry-prometheus")

    // Persistence: each service owns its own PostgreSQL database, schema managed by Flyway
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-flyway")
    implementation("org.flywaydb:flyway-database-postgresql")
    runtimeOnly("org.postgresql:postgresql")

    // Testing: real PostgreSQL via Testcontainers
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation("org.springframework.boot:spring-boot-starter-actuator-test")
    testImplementation("org.springframework.boot:spring-boot-starter-data-jpa-test")
    testImplementation("org.springframework.boot:spring-boot-testcontainers")
    testImplementation("org.testcontainers:testcontainers-junit-jupiter")
    testImplementation("org.testcontainers:testcontainers-postgresql")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

springBoot {
    // Exposes build version/time on /actuator/info
    buildInfo()
}

// Only produce the executable boot jar (no "-plain" jar) to keep Docker builds simple.
tasks.named<Jar>("jar") {
    enabled = false
}

tasks.withType<Test> {
    useJUnitPlatform()
}
