#!/usr/bin/env bash
set -euo pipefail

# Backup Pigit MySQL (docker compose service: mysql)
ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
OUT_DIR="${1:-$ROOT_DIR/backups}"
STAMP="$(date -u +%Y%m%dT%H%M%SZ)"
FILE="$OUT_DIR/pigit-$STAMP.sql.gz"

mkdir -p "$OUT_DIR"
cd "$ROOT_DIR"

MYSQL_ROOT_PASSWORD="${MYSQL_ROOT_PASSWORD:-pigit_root}"

echo "Creating backup: $FILE"
docker compose exec -T mysql \
  mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" --single-transaction --routines --triggers pigit \
  | gzip -c > "$FILE"

echo "Done: $FILE ($(du -h "$FILE" | awk '{print $1}'))"
