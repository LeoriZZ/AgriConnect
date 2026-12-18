#!/usr/bin/env bash
# CI only. All services bind to loopback on a disposable hosted runner.
set -euo pipefail
[[ ${GITHUB_ACTIONS:-} == true && ${RUNNER_ENVIRONMENT:-} == github-hosted && ${GITHUB_REF:-} == refs/heads/v2 ]] || exit 2
umask 077
mkdir ops/tls ops/backups
export SITE_HOST=localhost BIND_ADDRESS=127.0.0.1
export SMTP_USER=fixture SMTP_HOST=smtp.example.invalid MAIL_FROM=no-reply@example.invalid
for name in POSTGRES_PASSWORD APP_DB_PASSWORD SMTP_PASSWORD MFA_KEY; do
  value=$(openssl rand -base64 32)
  echo "::add-mask::$value"
  export "$name=$value"
done
openssl req -x509 -newkey rsa:2048 -nodes -days 1 -subj /CN=db -addext subjectAltName=DNS:db \
    -keyout ops/tls/server.key -out ops/tls/server.crt 2>/dev/null
cp ops/tls/server.crt ops/tls/ca.crt
chmod 755 ops/tls
chmod 644 ops/tls/*.crt
dc() { docker compose --project-name "test_$GITHUB_RUN_ID" --file compose.prod.yml "$@"; }
db() { dc exec -T db "$@"; }
trap 'dc down --volumes' EXIT
dc config --quiet
dc up --build -d --wait --wait-timeout 180 || {
  dc ps
  dc logs --tail 120 api db web | grep -Ei 'exception|error|failed|fatal' | grep -Eiv 'password|secret|credential|token|key=|://|@' || true
  exit 1
}
dc cp web:/data/caddy/pki/authorities/local/root.crt ops/tls/edge.crt
probe() { curl --resolve localhost:443:127.0.0.1 --cacert ops/tls/edge.crt -fsS "https://localhost$1"; }
probe / | grep -q 'id="root"'
probe /api/v1/health | grep -q UP
probe /api/v1/environment | grep -q '"lab":false'
probe /api/v1/products | grep -q '"total":0'
db psql -U postgres -d marketplace -v ON_ERROR_STOP=1 -c 'create table recovery_probe(id integer primary key); insert into recovery_probe values(42)'
archive=$(db bash /ops/backup.sh)
db bash /ops/check-backup.sh
db bash /ops/restore.sh "$archive" restore_test
test "$(db psql -U postgres -d restore_test -Atc 'select id from recovery_probe')" = 42
test "$(db psql -U postgres -d restore_test -Atc 'select count(*) from flyway_schema_history where success')" = 8
if db bash /ops/restore.sh "$archive" marketplace; then exit 1; fi
if db bash /ops/restore.sh "$archive" restore_test; then exit 1; fi
db bash -c 'printf "corrupt" >> "/backups/$1"' check "$archive"
if db bash /ops/restore.sh "$archive" restore_corrupt; then exit 1; fi
db touch /backups/FAILED
if db bash /ops/check-backup.sh; then exit 1; fi
echo "Private HTTPS, healthy production API, empty catalogue, recovery drill and failure detection passed"
