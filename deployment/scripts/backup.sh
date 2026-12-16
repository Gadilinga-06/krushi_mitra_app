#!/usr/bin/env bash
# ============================================================================
# Krushi Mitra - Encrypted Daily Database & Uploads Backup Script
# Features:
#   - TLS-verified mysqldump export compatible with TiDB Cloud Starter & MySQL 8+
#   - AES-256-CBC + PBKDF2 encryption using dedicated key (/etc/krushimitra/backup.key)
#   - Encrypted uploads archive (AES-encrypted scheme docs, receipts, disease photos)
#   - Integrity verification (decrypt + gzip -t + SQL footer check) BEFORE pruning
#   - 30-day retention target (NEVER deletes the only remaining valid backup)
#   - Optional offsite sync via rclone (e.g. Cloudflare R2 / Google Drive free tier)
#   - Failure alerting via syslog/journald and structured backup log
# ============================================================================
set -euo pipefail

ENV_FILE="${KRUSHIMITRA_ENV_FILE:-/etc/krushimitra/krushimitra.env}"
KEY_FILE="${BACKUP_KEY_FILE:-/etc/krushimitra/backup.key}"
LOG_FILE="${BACKUP_LOG_FILE:-/var/log/krushimitra/backup.log}"

log_msg() {
    local level="$1"; shift
    local ts
    ts="$(date '+%Y-%m-%dT%H:%M:%S%z')"
    echo "${ts} [${level}] $*" | tee -a "${LOG_FILE}" >/dev/null
    if [[ "${level}" == "ERROR" ]]; then
        logger -t krushimitra-backup -p user.err "$*" || true
        echo "${ts} [ERROR] $*" >&2
    else
        logger -t krushimitra-backup -p user.info "$*" || true
    fi
}

on_error() {
    local exit_code=$?
    log_msg "ERROR" "Backup FAILED (exit=${exit_code}) at line ${BASH_LINENO[0]}. Investigate immediately!"
    exit "${exit_code}"
}
trap on_error ERR

mkdir -p "$(dirname "${LOG_FILE}")"

if [[ -r "${ENV_FILE}" ]]; then
    # shellcheck disable=SC1090
    set -a; source "${ENV_FILE}"; set +a
fi

BACKUP_DIR="${BACKUP_DIR:-/var/backups/krushimitra}"
RETENTION_DAYS="${BACKUP_RETENTION_DAYS:-30}"
UPLOAD_DIR="${UPLOAD_DIR:-/opt/krushimitra/uploads}"
DB_PORT="${DB_PORT:-4000}"
DB_SSL_MODE="${DB_SSL_MODE:-VERIFY_IDENTITY}"

if [[ -z "${BACKUP_ENCRYPTION_KEY:-}" ]]; then
    if [[ -r "${KEY_FILE}" ]]; then
        BACKUP_ENCRYPTION_KEY="$(tr -d '\r\n' < "${KEY_FILE}")"
    fi
fi

if [[ -z "${BACKUP_ENCRYPTION_KEY:-}" ]]; then
    log_msg "ERROR" "BACKUP_ENCRYPTION_KEY is missing and ${KEY_FILE} is unreadable."
    exit 1
fi
export BACKUP_ENCRYPTION_KEY

for var in DB_HOST DB_NAME DB_USERNAME DB_PASSWORD; do
    if [[ -z "${!var:-}" ]]; then
        log_msg "ERROR" "Required database variable ${var} is not set."
        exit 1
    fi
done

mkdir -p "${BACKUP_DIR}/db" "${BACKUP_DIR}/uploads"
chmod 0700 "${BACKUP_DIR}" "${BACKUP_DIR}/db" "${BACKUP_DIR}/uploads"

TS="$(date +%Y%m%d-%H%M%S)"
TMP_DIR="$(mktemp -d)"
trap 'rm -rf "${TMP_DIR}"' EXIT

RAW_SQL="${TMP_DIR}/krushimitra-${TS}.sql"
GZ_SQL="${TMP_DIR}/krushimitra-${TS}.sql.gz"
ENC_SQL="${BACKUP_DIR}/db/krushimitra-${TS}.sql.gz.enc"

log_msg "INFO" "Starting encrypted DB export for ${DB_NAME} from ${DB_HOST}:${DB_PORT}..."

MYSQL_PWD="${DB_PASSWORD}" mysqldump \
    --host="${DB_HOST}" \
    --port="${DB_PORT}" \
    --user="${DB_USERNAME}" \
    --ssl-mode="${DB_SSL_MODE}" \
    --single-transaction \
    --quick \
    --routines \
    --triggers \
    --events \
    --set-gtid-purged=OFF \
    --skip-lock-tables \
    --databases "${DB_NAME}" \
    > "${RAW_SQL}"

if ! grep -q "Dump completed" "${RAW_SQL}"; then
    log_msg "ERROR" "mysqldump output did not contain completion marker."
    exit 1
fi

gzip -9 -c "${RAW_SQL}" > "${GZ_SQL}"
openssl enc -aes-256-cbc -pbkdf2 -iter 100000 -salt \
    -in "${GZ_SQL}" -out "${ENC_SQL}" \
    -pass env:BACKUP_ENCRYPTION_KEY
chmod 0600 "${ENC_SQL}"
sha256sum "${ENC_SQL}" > "${ENC_SQL}.sha256"

# Immediate verification: checksum + decrypt + gzip test + SQL check
sha256sum -c "${ENC_SQL}.sha256" >/dev/null
VERIFY_GZ="${TMP_DIR}/verify.sql.gz"
openssl enc -d -aes-256-cbc -pbkdf2 -iter 100000 \
    -in "${ENC_SQL}" -out "${VERIFY_GZ}" \
    -pass env:BACKUP_ENCRYPTION_KEY
gzip -t "${VERIFY_GZ}"
if ! zgrep -q "CREATE TABLE" "${VERIFY_GZ}"; then
    log_msg "ERROR" "Backup verification failed: no CREATE TABLE found in decrypted dump."
    rm -f "${ENC_SQL}" "${ENC_SQL}.sha256"
    exit 1
fi
log_msg "INFO" "Verified encrypted DB backup: ${ENC_SQL} ($(du -h "${ENC_SQL}" | awk '{print $1}'))"

# Encrypted backup of uploads directory (documents, receipts, leaf photos)
ENC_UPLOADS=""
if [[ -d "${UPLOAD_DIR}" ]]; then
    TAR_UPLOADS="${TMP_DIR}/uploads-${TS}.tar.gz"
    ENC_UPLOADS="${BACKUP_DIR}/uploads/uploads-${TS}.tar.gz.enc"
    tar -czf "${TAR_UPLOADS}" -C "$(dirname "${UPLOAD_DIR}")" "$(basename "${UPLOAD_DIR}")"
    openssl enc -aes-256-cbc -pbkdf2 -iter 100000 -salt \
        -in "${TAR_UPLOADS}" -out "${ENC_UPLOADS}" \
        -pass env:BACKUP_ENCRYPTION_KEY
    chmod 0600 "${ENC_UPLOADS}"
    sha256sum "${ENC_UPLOADS}" > "${ENC_UPLOADS}.sha256"
    sha256sum -c "${ENC_UPLOADS}.sha256" >/dev/null
    log_msg "INFO" "Verified encrypted uploads backup: ${ENC_UPLOADS}"
fi

# Offsite copy (Cloudflare R2 / Google Drive / B2 via rclone)
if [[ -n "${BACKUP_OFFSITE_REMOTE:-}" ]]; then
    if ! command -v rclone >/dev/null 2>&1; then
        log_msg "ERROR" "BACKUP_OFFSITE_REMOTE is set (${BACKUP_OFFSITE_REMOTE}) but rclone is not installed."
        exit 1
    fi
    rclone copy "${ENC_SQL}" "${BACKUP_OFFSITE_REMOTE}/db/"
    rclone copy "${ENC_SQL}.sha256" "${BACKUP_OFFSITE_REMOTE}/db/"
    if [[ -n "${ENC_UPLOADS}" ]]; then
        rclone copy "${ENC_UPLOADS}" "${BACKUP_OFFSITE_REMOTE}/uploads/"
        rclone copy "${ENC_UPLOADS}.sha256" "${BACKUP_OFFSITE_REMOTE}/uploads/"
    fi
    log_msg "INFO" "Offsite backup copy synced to ${BACKUP_OFFSITE_REMOTE}."
else
    log_msg "INFO" "BACKUP_OFFSITE_REMOTE not set; local encrypted backup only (configure rclone for offsite copy)."
fi

# Retention pruning: ONLY after successful verified backup, and NEVER delete the last remaining backup!
DB_BACKUP_COUNT="$(find "${BACKUP_DIR}/db" -maxdepth 1 -type f -name 'krushimitra-*.sql.gz.enc' | wc -l)"
if [[ "${DB_BACKUP_COUNT}" -gt 1 ]]; then
    while IFS= read -r old_file; do
        remaining="$(find "${BACKUP_DIR}/db" -maxdepth 1 -type f -name 'krushimitra-*.sql.gz.enc' | wc -l)"
        if [[ "${remaining}" -le 1 ]]; then
            log_msg "INFO" "Stopping retention prune to preserve last remaining DB backup."
            break
        fi
        rm -f "${old_file}" "${old_file}.sha256"
        log_msg "INFO" "Pruned expired DB backup: ${old_file}"
    done < <(find "${BACKUP_DIR}/db" -maxdepth 1 -type f -name 'krushimitra-*.sql.gz.enc' -mtime +"${RETENTION_DAYS}" | sort)
fi

UPLOAD_BACKUP_COUNT="$(find "${BACKUP_DIR}/uploads" -maxdepth 1 -type f -name 'uploads-*.tar.gz.enc' | wc -l)"
if [[ "${UPLOAD_BACKUP_COUNT}" -gt 1 ]]; then
    while IFS= read -r old_up; do
        remaining="$(find "${BACKUP_DIR}/uploads" -maxdepth 1 -type f -name 'uploads-*.tar.gz.enc' | wc -l)"
        if [[ "${remaining}" -le 1 ]]; then
            break
        fi
        rm -f "${old_up}" "${old_up}.sha256"
        log_msg "INFO" "Pruned expired uploads backup: ${old_up}"
    done < <(find "${BACKUP_DIR}/uploads" -maxdepth 1 -type f -name 'uploads-*.tar.gz.enc' -mtime +"${RETENTION_DAYS}" | sort)
fi

log_msg "INFO" "Backup job completed successfully."
