#!/usr/bin/env bash
set -euo pipefail

# Restore Pigit MySQL from a .sql or .sql.gz dump
ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
DUMP="${1:-}"

if [[ -z "$DUMP" || ! -f "$DUMP" ]]; then
  echo "Usage: $0 <backup.sql|backup.sql.gz>" >&2
  exit 1
fi

cd "$ROOT_DIR"
MYSQL_ROOT_PASSWORD="${MYSQL_ROOT_PASSWORD:-pigit_root}"

echo "Restoring $DUMP into pigit..."
if [[ "$DUMP" == *.gz ]]; then
  gunzip -c "$DUMP" | docker compose exec -T mysql mysql -uroot -p"$MYSQL_ROOT_PASSWORD" pigit
else
  docker compose exec -T mysql mysql -uroot -p"$MYSQL_ROOT_PASSWORD" pigit < "$DUMP"
fi

echo "Restore complete."
