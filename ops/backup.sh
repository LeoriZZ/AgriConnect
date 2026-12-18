#!/usr/bin/env bash
set -euo pipefail
umask 077
cd /backups
stamp=$(date -u +%Y%m%dT%H%M%SZ)
file="marketplace-$stamp.dump"
trap 'echo "AgriConnect backup failed" >&2; touch FAILED' ERR
test ! -e "$file"
tmp=$(mktemp .pending.XXXXXXXX)
trap 'rm -f -- "$tmp"' EXIT
pg_dump -U postgres -Fc --no-owner --no-acl -d marketplace -f "$tmp"
pg_restore --list "$tmp" >/dev/null
mv -- "$tmp" "$file"
sha256sum "$file" >"$file.sha256"
date -u +%s > LAST_SUCCESS
rm -f FAILED
echo "$file"
