#!/usr/bin/env bash
# Apply least-privilege grants for pigit_app (run as MySQL root after Flyway).
set -euo pipefail

ROOT_PASSWORD="${MYSQL_ROOT_PASSWORD:-${DB_ROOT_PASSWORD:-}}"
APP_PASSWORD="${PIGIT_APP_DB_PASSWORD:-}"
MYSQL_HOST="${MYSQL_HOST:-mysql}"
MYSQL_PORT="${MYSQL_PORT:-3306}"
GRANT_FILE="${GRANT_FILE:-/grants/grant_app_user.sql}"

if [[ -z "$ROOT_PASSWORD" ]]; then
  echo "MYSQL_ROOT_PASSWORD is required" >&2
  exit 1
fi
if [[ -z "$APP_PASSWORD" ]]; then
  echo "PIGIT_APP_DB_PASSWORD is required" >&2
  exit 1
fi
if [[ ! -f "$GRANT_FILE" ]]; then
  echo "Grant file not found: $GRANT_FILE" >&2
  exit 1
fi

# Escape for sed replacement (password must not contain | or newlines ideally)
ESCAPED_PASSWORD=$(printf '%s' "$APP_PASSWORD" | sed -e 's/[&/\]/\\&/g')

echo "Waiting for MySQL at ${MYSQL_HOST}:${MYSQL_PORT}..."
for i in $(seq 1 60); do
  if mysqladmin ping -h "$MYSQL_HOST" -P "$MYSQL_PORT" -uroot -p"$ROOT_PASSWORD" --silent 2>/dev/null; then
    break
  fi
  sleep 2
  if [[ "$i" -eq 60 ]]; then
    echo "MySQL not ready" >&2
    exit 1
  fi
done

echo "Applying least-privilege grants for pigit_app..."
sed "s/CHANGE_ME_STRONG_PASSWORD/${ESCAPED_PASSWORD}/g" "$GRANT_FILE" \
  | mysql -h "$MYSQL_HOST" -P "$MYSQL_PORT" -uroot -p"$ROOT_PASSWORD"

echo "Done. pigit_app grants applied."
