#!/usr/bin/env bash
# ============================================================================
# Krushi Mitra - Service, HTTP, DB Probe, and Disk Health Verification
# Usage: ./health-check.sh [--retries N] [--delay SECONDS]
# ============================================================================
set -euo pipefail

RETRIES=1
DELAY=3
PORT="${PORT:-8080}"
DISK_WARN_PCT=85

while [[ $# -gt 0 ]]; do
    case "$1" in
        --retries) RETRIES="${2:-1}"; shift 2 ;;
        --delay)   DELAY="${2:-3}"; shift 2 ;;
        *)         echo "Unknown option: $1" >&2; exit 2 ;;
    esac
done

if [[ -r /etc/krushimitra/krushimitra.env ]]; then
    # shellcheck disable=SC1091
    set -a; source /etc/krushimitra/krushimitra.env; set +a
    PORT="${PORT:-8080}"
fi

check_once() {
    if command -v systemctl >/dev/null 2>&1; then
        if ! systemctl is-active --quiet krushimitra.service; then
            echo "FAIL: krushimitra.service is not active" >&2
            return 1
        fi
    fi

    local actuator_json
    actuator_json="$(curl -fsS --max-time 5 "http://127.0.0.1:${PORT}/actuator/health")" || {
        echo "FAIL: /actuator/health unreachable on 127.0.0.1:${PORT}" >&2
        return 1
    }
    local actuator_status
    actuator_status="$(echo "${actuator_json}" | jq -r '.status // empty')"
    if [[ "${actuator_status}" != "UP" ]]; then
        echo "FAIL: /actuator/health returned status='${actuator_status}'" >&2
        return 1
    fi

    local api_json
    api_json="$(curl -fsS --max-time 5 "http://127.0.0.1:${PORT}/api/health")" || {
        echo "FAIL: /api/health unreachable on 127.0.0.1:${PORT}" >&2
        return 1
    }
    local api_ok
    api_ok="$(echo "${api_json}" | jq -r '.success // false')"
    if [[ "${api_ok}" != "true" ]]; then
        echo "FAIL: /api/health returned success='${api_ok}'" >&2
        return 1
    fi

    local disk_pct
    disk_pct="$(df -P /opt/krushimitra 2>/dev/null | awk 'NR==2 {gsub("%",""); print $5}' || echo 0)"
    if [[ "${disk_pct}" -ge "${DISK_WARN_PCT}" ]]; then
        echo "WARN: Disk usage on /opt/krushimitra is ${disk_pct}% (>= ${DISK_WARN_PCT}%)" >&2
    fi

    echo "OK: service=active actuator=${actuator_status} api_health=${api_ok} disk=${disk_pct}%"
    return 0
}

for attempt in $(seq 1 "${RETRIES}"); do
    if check_once; then
        exit 0
    fi
    if [[ "${attempt}" -lt "${RETRIES}" ]]; then
        sleep "${DELAY}"
    fi
done

echo "ERROR: Health check failed after ${RETRIES} attempt(s)." >&2
exit 1
