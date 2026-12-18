# Backup and recovery · AgriConnect 2.0

Scope is an approved, isolated v2 installation using [Compose](compose.prod.yml). The hosted [rehearsal](ops/smoke.sh) uses disposable data. Never run a recovery drill against the lab or 1.0. A dump contains customer data, password hashes and encrypted authentication material. Restrict access, encrypt backups before off-site transfer, keep the MFA key in separate escrow and never commit archives.

## Daily automated backup

Create `ops/backups` on a restricted volume. Use a private scheduler account with Docker access on the approved Linux host. Put this shell function in the maintenance script, replacing the example absolute paths with the installed paths.

~~~bash
cd /srv/agriconnect-v2 || exit 1
dc() { docker compose --env-file /etc/agriconnect/v2.env -f compose.prod.yml "$@"; }
dc exec -T db bash /ops/backup.sh
dc exec -T db bash /ops/check-backup.sh
~~~

Example host cron entries use an exclusive lock to prevent overlapping jobs. Configure the scheduler to send nonzero exit alerts to the operator.

~~~cron
15 2 * * * cd /srv/agriconnect-v2 && flock -n /run/lock/agri-v2.lock docker compose --env-file /etc/agriconnect/v2.env -f compose.prod.yml exec -T db bash /ops/backup.sh
45 * * * * cd /srv/agriconnect-v2 && docker compose --env-file /etc/agriconnect/v2.env -f compose.prod.yml exec -T db bash /ops/check-backup.sh
~~~

[Backup](ops/backup.sh) writes a private custom-format archive to a temporary path, reads the table of contents, renames it and records a SHA-256 sidecar and UTC heartbeat. A handled failure creates `FAILED`. The [watchdog](ops/check-backup.sh) checks that flag, a 26-hour age limit and the newest checksum. Monitor the scheduler itself externally. A checksum detects corruption but cannot authenticate an untrusted source.

Coordinate a write pause and a matching snapshot of the private photos volume, deployment version, configuration and certificates. Database dumps do not include these, roles or cluster configuration. Replicate encrypted copies to an independent failure domain. Proposed retention is seven daily and four weekly restore points subject to privacy review. No automatic deletion is enabled. Test a restore monthly and after major changes. With daily verified backups the target data-loss window is 24 hours. Recovery time awaits a timed drill at realistic size.

## Restore without overwriting a database

1. Use a separate, trusted PostgreSQL 17 environment with a `market` role created by [init.sh](ops/init.sh). Verify provenance, decryption and the sidecar. Copy an archive and its sidecar to its private `/backups` mount. Only restore trusted archives.
2. On that recovery host define `dc` as above. Set `ARCHIVE` to the actual basename emitted by the backup. Choose a unique fresh name beginning with `restore_`.

~~~bash
dc exec -T db bash /ops/restore.sh "$ARCHIVE" restore_review
dc exec -T db psql -U postgres -d restore_review -c 'select version,success from flyway_schema_history order by installed_rank'
dc exec -T db psql -U postgres -d restore_review -c 'select count(*) from inventory where available_qty < 0'
~~~

3. [Restore](ops/restore.sh) validates the name and checksum, creates a new database and runs a single-transaction restore with the application role. A name collision fails closed. Leave a failed target isolated for diagnosis. Never use `--clean` on a live database.
4. Compare migration checksums, table counts, totals, coupon usage, order lines and photo references with the source snapshot. Mount the matching photos, restore secret references, disable outbound delivery and use a private test API targeting the new database. Revoke outstanding mail links, invalidate sessions and reconcile used MFA codes against the incident timeline before any promotion.
5. Require owner review before routing traffic. Retain the previous database and artifacts for rollback. The CI drill checks a known row, all eight migrations, name collisions, disallowed targets, archive tampering and failure detection. It cannot verify a real operator's off-site copies.

Reference manuals cover [pg_dump](https://www.postgresql.org/docs/17/app-pgdump.html) and [pg_restore](https://www.postgresql.org/docs/17/app-pgrestore.html).
