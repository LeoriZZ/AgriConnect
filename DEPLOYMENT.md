# AgriConnect v2 release and recovery runbook

Planning only. An operator must obtain approval for Phase 8, the budget and a new target. Never merge into `main` or reuse the 1.0 Vercel project, environment variables, database or storage. Do not expose the lab launcher.

## Build and verify

Use a clean checkout of the reviewed `v2` SHA with JDK 21, Maven 3.9, Node 24 and a disposable local PostgreSQL instance for tests. Follow [setup](README.md) for a local `.env`. Never build from a directory containing production secrets.

~~~sh
(cd backend && mvn -B -ntp '-Dtest=*Test,*IT' package)
(cd frontend && npm ci && npm run lint && npm run typecheck && npm test && npm run build)
(cd frontend && ./node_modules/.bin/playwright install --with-deps chromium && PW_CHANNEL=chromium npm run e2e)
~~~

[Branch CI](.github/workflows/v2-ci.yml) runs only on pushes to `v2`. It uses a disposable loopback PostgreSQL container, per-run credentials, pinned official actions, one browser worker and no deployment job. Check the run against the exact SHA. Archive only the executable JAR and `frontend/dist`, tagged with the SHA and checksums. Preserve the previous artifacts.

## Runtime settings

| Setting | Production choice |
| --- | --- |
| `SPRING_PROFILES_ACTIVE` | `prod` only. Omit all lab variables, DEV_SCHEMA, dev origins, demo flags and Swagger overrides. |
| `JDBC_DATABASE_URL` | `jdbc:postgresql://db.example.invalid:5432/agri?sslmode=verify-full&sslrootcert=/run/ca.crt` is a template. Use a real matching hostname and mounted CA. No embedded user or password. Only these query options are accepted. The loopback-only test exception requires both server and database on 127.0.0.1. Check [pgJDBC SSL](https://jdbc.postgresql.org/documentation/ssl/). |
| `POSTGRES_USER` and `POSTGRES_PASSWORD` | Inject server-side from a managed secret or private service environment. Use a dedicated role and database. Only the migration principal should have DDL rights. Never put secrets in the JDBC URL, process arguments or Vite. |
| `DB_POOL_SIZE` | Default 10 maximum per process, one idle connection. Leave room for maintenance and migration connections. Confirm capacity before scaling. |
| `SERVER_ADDRESS` and `SERVER_PORT` | Prefer 127.0.0.1 and 8080 behind a local gateway. For private networking bind only as required and restrict ingress. |
| `PROD_ORIGINS` | Leave empty for same origin. If needed allow only exact HTTPS origins on the same site. Keep cookie attributes and CSRF enabled. |
| `IMAGE_STORAGE` | `local` with `IMAGE_DIR` set to an absolute, private persistent volume owned by the service. For a separately approved cloud test see [storage settings](README.md#configuration). Never switch stores without copying and verifying prior images. |

Serve only the contents of `frontend/dist` from the site root. Leave `VITE_API_BASE_URL` unset for same-origin `/api/v1`. Cache fingerprinted assets immutably, revalidate HTML and unversioned WebP files. Disable intermediary caching of API replies, especially sessions and protected images. Use HTTPS with automatic renewal and HTTP redirection. Restrict API request sizes to the configured multipart limit. Preserve Host, forward the verified original scheme, strip spoofed proxy headers and trust only the private gateway. Spring must see the correct scheme and host for origin checks. Configure and verify container-specific forwarded-header handling before enabling it. Apply HSTS after TLS validation, nosniff, a restrictive referrer policy and a tested CSP. Start CSP in report-only mode, allowing local assets and the inline style attributes used by charts. Disallow framing. Do not expose management, source maps containing private material, Swagger, database ports or backup files.

## Migration and startup

1. Pause writes and take a matched recovery point. Restore a copy into staging and inspect Flyway history. Never edit an applied migration or use Flyway clean. V6 adds a pending flag and indexes. Estimate index lock time on a production-sized copy.
2. In a trusted environment start one migration-capable instance with the new JAR and Flyway enabled. Keep it out of traffic until validation succeeds. If running with a separate runtime role, grant the required schema use, DML and sequence grants. Use `SPRING_FLYWAY_ENABLED=false` on runtime instances only after separately validating the same migration set. Hibernate still validates mappings.
3. Run the service as a non-root account with the private environment injected. In the release directory run `java -jar agriconnect-2.0.0-SNAPSHOT.jar`. Use process supervision and allow graceful shutdown. Initial administrator creation requires a separate trusted interactive launch with `--server.address=127.0.0.1 --server.port=0 --setup-admin`. The local Windows development command must never target production.
4. Require HTTP 200 and `{"status":"UP"}` from `GET /api/v1/health`. Check anonymous browsing, sign-in, Secure cookie, CSRF, restricted routes, image reads and sign-out through the gateway. Exercise test checkout, moderation and restoration in isolated staging. Check the database for fixture markers and verify the real site has no lab banner. Only then consider a separately approved cutover.

## Backups, recovery and rollback

Use encrypted, access-controlled off-host backups. Record the release SHA, migration version, image snapshot and checksums. Configure a protected PostgreSQL service file and passfile. Use a backup role with complete read access. The commands below assume preconfigured services for the source and a **new empty, isolated restore database**. Run inside private backup storage. Review the [PostgreSQL dump guide](https://www.postgresql.org/docs/17/backup-dump.html) and [restore options](https://www.postgresql.org/docs/17/app-pgrestore.html).

~~~sh
umask 077
pg_dump --dbname=service=agri_source --format=custom --file=agri-release.dump
pg_restore --list agri-release.dump
pg_restore --exit-on-error --no-owner --no-acl --dbname=service=agri_restore agri-release.dump
~~~

Quiesce image writes and checkout while capturing coordinated snapshots. Restore images into a new dedicated location. Reapply grants, verify Flyway checksums, compare counts for orders, lines, stock, coupons and gallery references, sample actual image reads, and rehearse a restart before using the restored environment. Define recovery-time and data-loss objectives with the owner. A daily snapshot plus a pre-release snapshot is an initial proposal. Enable point-in-time recovery if the agreed loss window requires it.

For a failed release, stop new writes and keep the failed database for reconciliation. Roll back both artifacts together only after checking schema compatibility. Pre-V6 code ignores pending image state, so reconcile or quarantine pending rows first. If incompatible, restore the paired database and images to a fresh isolated target, reconcile changes since the snapshot, validate and switch traffic through the gateway. Prefer a forward migration when it preserves newer orders. Never overwrite the only live copy. Invalidate sessions, review alerts, document the incident and rotate credentials if exposed.
