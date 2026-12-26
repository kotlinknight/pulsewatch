plugins {
    `kotlin-dsl`
}

repositories {
    gradlePluginPortal()
    mavenCentral()
}

dependencies {
    // Versions of the Gradle plugins applied by the shared convention plugin.
    implementation("org.springframework.boot:spring-boot-gradle-plugin:4.2.1")
    implementation("io.spring.gradle:dependency-management-plugin:1.1.7")
}
