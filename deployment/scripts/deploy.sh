#!/usr/bin/env bash
# ============================================================================
# Krushi Mitra - Zero-Downtime-Oriented Idempotent JAR Deployment & Rollback
# Usage:
#   sudo ./deploy.sh /path/to/krushi-mitra-0.0.1-SNAPSHOT.jar
#   sudo ./deploy.sh --rollback
# ============================================================================
set -euo pipefail

APP_USER="krushimitra"
APP_GROUP="krushimitra"
APP_DIR="/opt/krushimitra"
RELEASES_DIR="${APP_DIR}/releases"
CURRENT_LINK="${APP_DIR}/app.jar"
PREV_FILE="${APP_DIR}/previous_release"
SERVICE_NAME="krushimitra.service"
KEEP_RELEASES=5
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

if [[ "${EUID}" -ne 0 ]]; then
    echo "ERROR: Run deploy.sh as root (e.g., sudo ./deploy.sh ...)." >&2
    exit 1
fi

rollback_release() {
    if [[ ! -f "${PREV_FILE}" ]]; then
        echo "ERROR: No previous release recorded at ${PREV_FILE}." >&2
        exit 1
    fi
    local prev_target
    prev_target="$(cat "${PREV_FILE}")"
    if [[ ! -f "${prev_target}" ]]; then
        echo "ERROR: Recorded previous JAR does not exist: ${prev_target}" >&2
        exit 1
    fi
    echo "==> Rolling back ${CURRENT_LINK} -> ${prev_target}"
    ln -sfn "${prev_target}" "${CURRENT_LINK}"
    chown -h "${APP_USER}:${APP_GROUP}" "${CURRENT_LINK}"
    systemctl restart "${SERVICE_NAME}"
    "${SCRIPT_DIR}/health-check.sh" --retries 15 --delay 4
    echo "Rollback succeeded."
}

if [[ "${1:-}" == "--rollback" ]]; then
    rollback_release
    exit 0
fi

JAR_SOURCE="${1:-}"
if [[ -z "${JAR_SOURCE}" || ! -f "${JAR_SOURCE}" ]]; then
    echo "Usage: $0 <path-to-spring-boot-jar> | --rollback" >&2
    exit 1
fi

if [[ ! -f /etc/krushimitra/krushimitra.env ]]; then
    echo "ERROR: Missing /etc/krushimitra/krushimitra.env. Run install.sh and configure environment first." >&2
    exit 1
fi

if grep -qE '<YOUR_|<GENERATE_|<STRONG_' /etc/krushimitra/krushimitra.env; then
    echo "ERROR: /etc/krushimitra/krushimitra.env still contains placeholder values (<YOUR_...>/<GENERATE_...>)." >&2
    exit 1
fi

echo "==> Verifying JAR integrity..."
if ! unzip -tq "${JAR_SOURCE}" >/dev/null 2>&1; then
    echo "ERROR: JAR archive integrity check failed: ${JAR_SOURCE}" >&2
    exit 1
fi

TIMESTAMP="$(date +%Y%m%d-%H%M%S)"
RELEASE_JAR="${RELEASES_DIR}/krushi-mitra-${TIMESTAMP}.jar"

if [[ -L "${CURRENT_LINK}" ]]; then
    readlink -f "${CURRENT_LINK}" > "${PREV_FILE}" || true
fi

echo "==> Staging new release at ${RELEASE_JAR}..."
install -o "${APP_USER}" -g "${APP_GROUP}" -m 0550 "${JAR_SOURCE}" "${RELEASE_JAR}"
sha256sum "${RELEASE_JAR}" > "${RELEASE_JAR}.sha256"

ln -sfn "${RELEASE_JAR}" "${CURRENT_LINK}"
chown -h "${APP_USER}:${APP_GROUP}" "${CURRENT_LINK}"

echo "==> Restarting ${SERVICE_NAME}..."
systemctl restart "${SERVICE_NAME}"

echo "==> Waiting for health check..."
if ! "${SCRIPT_DIR}/health-check.sh" --retries 20 --delay 4; then
    echo "ERROR: Health check failed after deployment! Attempting automatic rollback..." >&2
    if [[ -f "${PREV_FILE}" ]]; then
        rollback_release
    fi
    exit 1
fi

echo "==> Pruning releases older than the newest ${KEEP_RELEASES}..."
mapfile -t old_jars < <(ls -1t "${RELEASES_DIR}"/krushi-mitra-*.jar 2>/dev/null | tail -n +$((KEEP_RELEASES + 1)) || true)
for jar in "${old_jars[@]:-}"; do
    [[ -n "${jar}" ]] || continue
    rm -f "${jar}" "${jar}.sha256"
done

echo "Deployment succeeded: $(readlink -f "${CURRENT_LINK}")"
