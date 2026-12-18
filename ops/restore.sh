#!/usr/bin/env bash
set -euo pipefail
cd /backups
file=${1:?archive basename required}
target=${2:?new recovery database required}
[[ "$file" =~ ^marketplace-[0-9]{8}T[0-9]{6}Z\.dump$ && "$target" =~ ^restore_[a-z0-9_]{1,40}$ ]] || exit 2
[[ ! -L "$file" && -f "$file" && -f "$file.sha256" ]] || exit 2
test "$(sha256sum "$file")" = "$(cat "$file.sha256")"
# A collision fails here. Never overwrite an existing database.
createdb -U postgres -T template0 -O market "$target"
pg_restore --exit-on-error --single-transaction --no-owner --no-acl -U postgres --role=market -d "$target" "$file"
psql -X -U postgres -d "$target" -v ON_ERROR_STOP=1 -c 'select count(*) as applied from flyway_schema_history where success'
