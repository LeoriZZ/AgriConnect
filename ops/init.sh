#!/usr/bin/env bash
# Sourced by the official Postgres entrypoint on an empty volume.
psql -X -v ON_ERROR_STOP=1 -U postgres -d marketplace <<'SQL'
\getenv secret APP_DB_PASSWORD
CREATE ROLE market LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE PASSWORD :'secret';
REVOKE CREATE ON SCHEMA public FROM PUBLIC;
GRANT USAGE, CREATE ON SCHEMA public TO market;
SQL
