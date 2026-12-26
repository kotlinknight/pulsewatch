rootProject.name = "pulsewatch"

// Each microservice is an independent Spring Boot application living under services/.
// Services are registered here as they are added to the monorepo.
include("services:auth-service")
include("services:monitor-service")
include("services:incident-service")
