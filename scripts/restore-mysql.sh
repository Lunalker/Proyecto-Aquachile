#!/usr/bin/env bash
set -euo pipefail

# Uso:
#   MYSQLHOST=... MYSQLPORT=3306 MYSQLDATABASE=railway MYSQLUSER=root MYSQLPASSWORD=... ./scripts/restore-mysql.sh ./backups/archivo.sql.gz

if [[ $# -lt 1 ]]; then
  echo "Uso: $0 <ruta_respaldo.sql.gz>" >&2
  exit 1
fi

BACKUP_FILE="$1"
if [[ ! -f "${BACKUP_FILE}" ]]; then
  echo "Error: no existe el archivo '${BACKUP_FILE}'." >&2
  exit 1
fi

DB_HOST="${DB_HOST:-${MYSQLHOST:-localhost}}"
DB_PORT="${DB_PORT:-${MYSQLPORT:-3306}}"
DB_NAME="${DB_NAME:-${MYSQLDATABASE:-aquachile_db}}"
DB_USER="${DB_USERNAME:-${MYSQLUSER:-root}}"
DB_PASS="${DB_PASSWORD:-${MYSQLPASSWORD:-}}"

if [[ -z "${DB_PASS}" ]]; then
  echo "Error: define DB_PASSWORD o MYSQLPASSWORD antes de restaurar." >&2
  exit 1
fi

echo "ATENCIÓN: Se restaurará '${BACKUP_FILE}' sobre la base '${DB_NAME}' en ${DB_HOST}:${DB_PORT}."
read -r -p "Escribe exactamente RESTAURAR_BASE_DATOS para continuar: " CONFIRMACION
if [[ "${CONFIRMACION}" != "RESTAURAR_BASE_DATOS" ]]; then
  echo "Operación cancelada por el usuario."
  exit 1
fi

gunzip -c "${BACKUP_FILE}" | MYSQL_PWD="${DB_PASS}" mysql \
  --host="${DB_HOST}" \
  --port="${DB_PORT}" \
  --user="${DB_USER}" \
  "${DB_NAME}"

echo "Restauración finalizada correctamente."