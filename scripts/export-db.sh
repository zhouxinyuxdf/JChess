#!/bin/bash
# Export xiangqi database for import into a new MySQL server.
# Usage: ./export-db.sh [output_file]
# If output_file is omitted, creates xiangqi_export_YYYYMMDD_HHMMSS.sql in current directory.

set -e

# Connection (override via env or edit here)
DB_HOST="${DB_HOST:-localhost}"
DB_PORT="${DB_PORT:-3306}"
DB_NAME="${DB_NAME:-xiangqi}"
DB_USER="${DB_USER:-root}"
DB_PASS="${DB_PASS:-123456}"

if [ -n "$1" ]; then
  OUT_FILE="$1"
else
  OUT_FILE="xiangqi_export_$(date +%Y%m%d_%H%M%S).sql"
fi

echo "Exporting database: $DB_NAME @ $DB_HOST:$DB_PORT -> $OUT_FILE"

mysqldump \
  --host="$DB_HOST" \
  --port="$DB_PORT" \
  --user="$DB_USER" \
  --password="$DB_PASS" \
  --single-transaction \
  --routines \
  --triggers \
  --events \
  --set-gtid-purged=OFF \
  --default-character-set=utf8mb4 \
  "$DB_NAME" > "$OUT_FILE"

echo "Done. File: $OUT_FILE"