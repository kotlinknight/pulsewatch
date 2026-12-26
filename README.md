# PulseWatch

> A 24/7 uptime & API monitoring platform — think a mini UptimeRobot / status.github.com —
> built as Spring Boot microservices and deployed to Azure Kubernetes Service via GitHub Actions.

PulseWatch pings your websites/APIs on a schedule, records latency & uptime, opens incidents when
something goes down, fires Discord/Slack/Webhook alerts, and serves a public status page.

## Architecture

| Component          | Port | Responsibility                                                              |
|--------------------|------|-----------------------------------------------------------------------------|
| `auth-service`     | 8081 | Users, workspaces, RBAC, RS256 JWT issuing + JWKS endpoint                  |
| `monitor-service`  | 8082 | Monitor CRUD, distributed scheduled HTTP probing, uptime/latency stats      |
| `incident-service` | 8083 | Incident lifecycle, alert channels (Discord/Slack/Webhook), public status   |
| `web-ui`           | —    | React + Vite dashboard and public status page                               |
| gateway (Nginx)    | 8080 | Single entry point routing `/api/**` to services (mirrors AKS Ingress)      |
| PostgreSQL         | 5432 | One server, one database per service (`auth_db`, `monitor_db`, `incident_db`) |
| RabbitMQ           | 5672 | Async events between services (UI on 15672)                                 |

## Repository layout

```text
.
├── buildSrc/            # Shared Gradle convention plugin for all Spring Boot services
├── services/
│   ├── auth-service/
│   ├── monitor-service/
│   └── incident-service/
├── web-ui/              # (Phase 5) React + Vite frontend
├── deploy/
│   ├── docker-compose.yml
│   ├── postgres/        # DB bootstrap scripts
│   ├── nginx/           # Local API gateway config
│   └── helm/            # (Phase 6) Kubernetes Helm chart
├── infra/               # (Phase 6) Azure provisioning scripts
└── .github/workflows/   # (Phase 6) CI/CD pipelines
```

## Tech stack

Java 25 · Spring Boot 4.2 · Gradle (Kotlin DSL) · PostgreSQL 17 · Flyway · RabbitMQ · Nginx ·
React + Vite · Docker · Helm · Azure AKS · Azure Database for PostgreSQL · GitHub Actions · GHCR
