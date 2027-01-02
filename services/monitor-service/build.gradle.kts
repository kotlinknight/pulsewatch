// PulseWatch monitor-service: monitor CRUD, scheduled HTTP probing and uptime/latency stats.
plugins {
    id("pulsewatch.spring-service")
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")

    testImplementation("org.springframework.boot:spring-boot-starter-security-test")
    testImplementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server-test")
}