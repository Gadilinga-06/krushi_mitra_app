#!/usr/bin/env bash
# ============================================================================
# Krushi Mitra - Encrypted Backup Verification & Safe Restore Script
# Usage:
#   ./restore.sh --verify-only /var/backups/krushimitra/db/krushimitra-YYYYMMDD-HHMMSS.sql.gz.enc
#   ./restore.sh --target-db krushi_mitra_restore_test /var/backups/krushimitra/db/krushimitra-*.sql.gz.enc
# ============================================================================
set -euo pipefail

ENV_FILE="${KRUSHIMITRA_ENV_FILE:-/etc/krushimitra/krushimitra.env}"
KEY_FILE="${BACKUP_KEY_FILE:-/etc/krushimitra/backup.key}"

VERIFY_ONLY=false
TARGET_DB=""
BACKUP_FILE=""

while [[ $# -gt 0 ]]; do
    case "$1" in
        --verify-only) VERIFY_ONLY=true; shift ;;
        --target-db)   TARGET_DB="${2:-}"; shift 2 ;;
        -h|--help)
            echo "Usage: $0 [--verify-only] [--target-db <db_name>] <encrypted-backup.sql.gz.enc>"
            exit 0 ;;
        *) BACKUP_FILE="$1"; shift ;;
    esac
done

if [[ -z "${BACKUP_FILE}" || ! -f "${BACKUP_FILE}" ]]; then
    echo "ERROR: Encrypted backup file not found: '${BACKUP_FILE}'" >&2
    exit 1
fi

if [[ -r "${ENV_FILE}" ]]; then
    # shellcheck disable=SC1090
    set -a; source "${ENV_FILE}"; set +a
fi

if [[ -z "${BACKUP_ENCRYPTION_KEY:-}" && -r "${KEY_FILE}" ]]; then
    BACKUP_ENCRYPTION_KEY="$(tr -d '\r\n' < "${KEY_FILE}")"
fi

if [[ -z "${BACKUP_ENCRYPTION_KEY:-}" ]]; then
    echo "ERROR: BACKUP_ENCRYPTION_KEY is required (or readable ${KEY_FILE})." >&2
    exit 1
fi
export BACKUP_ENCRYPTION_KEY

if [[ -f "${BACKUP_FILE}.sha256" ]]; then
    echo "==> Verifying SHA-256 checksum..."
    sha256sum -c "${BACKUP_FILE}.sha256"
fi

TMP_DIR="$(mktemp -d)"
trap 'rm -rf "${TMP_DIR}"' EXIT

DEC_GZ="${TMP_DIR}/restore.sql.gz"
DEC_SQL="${TMP_DIR}/restore.sql"

echo "==> Decrypting backup..."
openssl enc -d -aes-256-cbc -pbkdf2 -iter 100000 \
    -in "${BACKUP_FILE}" -out "${DEC_GZ}" \
    -pass env:BACKUP_ENCRYPTION_KEY

echo "==> Validating gzip and SQL structure..."
gzip -t "${DEC_GZ}"
gzip -dc "${DEC_GZ}" > "${DEC_SQL}"

TABLE_COUNT="$(grep -c '^CREATE TABLE' "${DEC_SQL}" || true)"
HAS_FOOTER="$(grep -c 'Dump completed' "${DEC_SQL}" || true)"
echo "    Detected CREATE TABLE statements: ${TABLE_COUNT}, Dump completed marker: ${HAS_FOOTER}"
if [[ "${TABLE_COUNT}" -lt 1 || "${HAS_FOOTER}" -lt 1 ]]; then
    echo "ERROR: Decrypted SQL dump appears incomplete or corrupted." >&2
    exit 1
fi

if [[ "${VERIFY_ONLY}" == "true" ]]; then
    echo "OK: Backup verification passed cleanly (no database modified)."
    exit 0
fi

for var in DB_HOST DB_USERNAME DB_PASSWORD; do
    if [[ -z "${!var:-}" ]]; then
        echo "ERROR: Required database variable ${var} is not set." >&2
        exit 1
    fi
done

DB_PORT="${DB_PORT:-4000}"
DB_SSL_MODE="${DB_SSL_MODE:-VERIFY_IDENTITY}"
EFFECTIVE_DB="${TARGET_DB:-${DB_NAME:-}}"
if [[ -z "${EFFECTIVE_DB}" ]]; then
    echo "ERROR: Specify --target-db <name> or set DB_NAME." >&2
    exit 1
fi

echo "WARNING: About to restore ${BACKUP_FILE} into database '${EFFECTIVE_DB}' on ${DB_HOST}:${DB_PORT}."
read -r -p "Type 'RESTORE ${EFFECTIVE_DB}' to confirm: " CONFIRM
if [[ "${CONFIRM}" != "RESTORE ${EFFECTIVE_DB}" ]]; then
    echo "Restore aborted."
    exit 1
fi

# Strip USE/CREATE DATABASE statements if restoring into an alternate verification DB
RESTORE_INPUT="${DEC_SQL}"
if [[ -n "${TARGET_DB}" ]]; then
    RESTORE_INPUT="${TMP_DIR}/restore-target.sql"
    sed -E '/^(CREATE DATABASE|USE )/d' "${DEC_SQL}" > "${RESTORE_INPUT}"
    MYSQL_PWD="${DB_PASSWORD}" mysql \
        --host="${DB_HOST}" --port="${DB_PORT}" --user="${DB_USERNAME}" \
        --ssl-mode="${DB_SSL_MODE}" \
        -e "CREATE DATABASE IF NOT EXISTS \`${EFFECTIVE_DB}\` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
fi

echo "==> Importing SQL into ${EFFECTIVE_DB}..."
MYSQL_PWD="${DB_PASSWORD}" mysql \
    --host="${DB_HOST}" --port="${DB_PORT}" --user="${DB_USERNAME}" \
    --ssl-mode="${DB_SSL_MODE}" \
    "${EFFECTIVE_DB}" < "${RESTORE_INPUT}"

echo "Restore into '${EFFECTIVE_DB}' completed successfully."
