#!/usr/bin/env bash
set -euo pipefail

# Uso:
#   MYSQLHOST=... MYSQLPORT=3306 MYSQLDATABASE=railway MYSQLUSER=root MYSQLPASSWORD=... ./scripts/backup-mysql.sh

DB_HOST="${DB_HOST:-${MYSQLHOST:-localhost}}"
DB_PORT="${DB_PORT:-${MYSQLPORT:-3306}}"
DB_NAME="${DB_NAME:-${MYSQLDATABASE:-aquachile_db}}"
DB_USER="${DB_USERNAME:-${MYSQLUSER:-root}}"
DB_PASS="${DB_PASSWORD:-${MYSQLPASSWORD:-}}"

if [[ -z "${DB_PASS}" ]]; then
  echo "Error: define DB_PASSWORD o MYSQLPASSWORD antes de ejecutar el respaldo." >&2
  exit 1
fi

BACKUP_DIR="${BACKUP_DIR:-./backups}"
mkdir -p "${BACKUP_DIR}"
TIMESTAMP="$(date +%Y%m%d_%H%M%S)"
OUT_FILE="${BACKUP_DIR}/aquachile_${DB_NAME}_${TIMESTAMP}.sql.gz"

echo "Generando respaldo lógico de '${DB_NAME}' desde ${DB_HOST}:${DB_PORT}..."
MYSQL_PWD="${DB_PASS}" mysqldump \
  --host="${DB_HOST}" \
  --port="${DB_PORT}" \
  --user="${DB_USER}" \
  --single-transaction \
  --routines \
  --triggers \
  --set-gtid-purged=OFF \
  "${DB_NAME}" | gzip > "${OUT_FILE}"

echo "Respaldo completado: ${OUT_FILE}"