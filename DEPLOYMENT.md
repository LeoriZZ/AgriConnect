# Private release rehearsal and rollback

This configuration belongs to AgriConnect **v2 only**. Public release, purchases and provisioning require explicit approval. Keep `main`, the existing Vercel site and its environment separate. No workflow publishes an image, provisions a host or deploys a service.

## Reproduce the rehearsal

The [v2 workflow](.github/workflows/v2-ci.yml) runs the regression suites and an independent [hosted Linux rehearsal](ops/smoke.sh). That script accepts only a disposable GitHub-hosted v2 run. It generates temporary credentials and a database certificate, builds both images, starts loopback HTTPS and a blank production database, checks the page, API, lab flag and product count, then tests backup and recovery. Its cleanup removes only volumes in that unique test project.

For an operator-managed rehearsal use a clean checkout of the reviewed SHA on an isolated Linux host with Docker Compose v2. Keep real secrets out of both Docker build contexts. Use [README](README.md#verify) to verify the source first. Do not use the dev `compose.yaml` for production.

1. Prepare a private copy of [ops/.env.example](ops/.env.example) outside the repo, mode 0600. Set `BIND_ADDRESS=127.0.0.1` and `SITE_HOST=localhost` for local testing. Keep the host field a single trusted hostname without a scheme, port or path. Set distinct random database passwords and a random Base64-encoded 32-byte `MFA_KEY`. Supply SMTP host, port, username, password and approved sender via a secret manager. Do not put values in commands, browser configuration or Git.
2. Mount a trusted CA at `ops/tls/ca.crt` and a matching server certificate and private key at `ops/tls/server.crt` and `ops/tls/server.key`. The certificate must identify DNS name `db`. Allow read access to public certificates for the container users and restrict the key to the host operator. [PostgreSQL TLS](https://www.postgresql.org/docs/17/ssl-tcp.html) and JDBC `sslmode=verify-full` are required. Create `ops/backups` privately. Check permissions, disk capacity and backup monitoring.
3. Run the commands below in the isolated checkout. Use unique project names for other environments. The application role is initialized only on an empty database volume. Changing an environment variable alone cannot rotate a stored database password.

~~~bash
dc() { docker compose --env-file /etc/agriconnect/v2.env -f compose.prod.yml "$@"; }
dc config --quiet
dc build --pull
dc up -d --wait --wait-timeout 180
dc ps
dc cp web:/data/caddy/pki/authorities/local/root.crt /tmp/agri-v2-local.crt
curl --cacert /tmp/agri-v2-local.crt https://localhost/api/v1/health
~~~

Caddy provides [local HTTPS](https://caddyserver.com/docs/automatic-https) for localhost. Do not globally trust the rehearsal CA. Expect a healthy API and empty production catalog. The web container serves hashed assets and forwards only `/api/v1/*` to the private JVM. Database and API ports are unpublished. Sessions use secure cookies. The backend uses a read-only root filesystem, writable temp space and persistent private photos. PostgreSQL, Caddy certificates and configuration have separate named volumes. Keep the database network internal.

4. In a private interactive terminal with recording disabled, provision a new admin with `dc run --rm --no-deps api --setup-admin --server.port=0`. For an existing password-bearing admin without MFA use `--enroll-admin` instead. Store the displayed codes privately, verify email and exercise sign-in. Follow [security instructions](SECURITY.md). Never enroll real accounts in the CI environment.
5. Rehearse [restore](BACKUP_RESTORE.md), restart persistence, authentication, moderation, image permissions, checkout and rollback. Capture versioned artifacts, image digests, configuration and database version. Before release pin reviewed base-image digests and scan OS packages. Confirm edge throttling, real SMTP and user-content rights.

## Monitoring

- Poll `GET /api/v1/health` from outside the private stack. It reads PostgreSQL. Alert on repeated timeouts or non-200 responses. Docker health alone does not restart an unhealthy process.
- Collect ECS logs privately. Index server-generated `X-Request-ID` values with timestamps, error classes and status. The request filter counts 429 and 5xx responses and flags requests over two seconds. Never collect cookies, request bodies, full URLs or mailbox links. Alert on mail failures and unexpected changes in errors or throttling.
- Sign in as an administrator to inspect `GET /api/v1/admin/operations`. Investigate sustained waiting connections, saturation of the ten-connection pool and shrinking photo space. Monitor PostgreSQL and backup volumes separately. Size pools against database limits before adding instances.
- [Backup monitoring](BACKUP_RESTORE.md) covers failure markers and stale or corrupt local backups. Connect a real alert destination and test operator response before opening access.

## Rollback

Stop incoming writes and preserve the failing stack and diagnostics. Verify the last known-good SHA, image digests, environment, photo snapshot and archive. Test the prior images privately against a compatible schema. Never roll back to a version that bypasses required MFA. If compatibility or security is uncertain, keep maintenance mode active and restore to a fresh private target. Validate migrations, counters, stock and order histories before authorized cutover. Preserve both datasets until reconciliation. Never edit applied migrations or use a volume-removing shutdown on a persistent environment. `dc stop` pauses services without deleting volumes.
