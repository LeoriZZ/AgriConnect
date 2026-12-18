#!/usr/bin/env bash
set -euo pipefail
cd /backups
if [[ -e FAILED || ! -f LAST_SUCCESS ]]; then echo 'Backup failed or missing' >&2; exit 1; fi
last=$(cat LAST_SUCCESS)
[[ "$last" =~ ^[0-9]{10}$ ]] || exit 1
age=$(( $(date -u +%s) - last ))
if (( age < 0 || age > 93600 )); then echo 'Backup heartbeat stale' >&2; exit 1; fi
shopt -s nullglob
checks=(marketplace-*.dump.sha256)
(( ${#checks[@]} )) || exit 1
sha256sum --check --status "${checks[-1]}"
