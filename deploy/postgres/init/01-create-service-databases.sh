#!/bin/bash
# Creates one database + one dedicated login role per microservice (database-per-service pattern).
# Runs automatically on the FIRST start of the Postgres container (empty data volume).
set -euo pipefail

create_service_db() {
  local db="$1" user="$2" password="$3"
  echo ">> Creating database '${db}' owned by role '${user}'"
  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres <<-EOSQL
    CREATE ROLE ${user} WITH LOGIN PASSWORD '${password}';
    CREATE DATABASE ${db} OWNER ${user};
    REVOKE ALL ON DATABASE ${db} FROM PUBLIC;
EOSQL
  # Postgres 15+ no longer grants CREATE on the public schema to everyone; give it to the owner.
  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "${db}" <<-EOSQL
    ALTER SCHEMA public OWNER TO ${user};
EOSQL
}

create_service_db auth_db     auth_user     "${AUTH_DB_PASSWORD}"
create_service_db monitor_db  monitor_user  "${MONITOR_DB_PASSWORD}"
create_service_db incident_db incident_user "${INCIDENT_DB_PASSWORD}"

echo ">> PulseWatch databases ready."
