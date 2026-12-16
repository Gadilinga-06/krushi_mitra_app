#!/usr/bin/env bash
# ============================================================================
# Krushi Mitra - Idempotent Ubuntu ARM64 (Oracle Cloud Always Free) Installer
# Safe to rerun multiple times. Does NOT auto-deploy or overwrite live secrets.
# ============================================================================
set -euo pipefail

APP_USER="krushimitra"
APP_GROUP="krushimitra"
APP_DIR="/opt/krushimitra"
RELEASES_DIR="${APP_DIR}/releases"
UPLOADS_DIR="${APP_DIR}/uploads"
CONF_DIR="/etc/krushimitra"
BACKUP_DIR="/var/backups/krushimitra"
LOG_DIR="/var/log/krushimitra"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
DEPLOY_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"

if [[ "${EUID}" -ne 0 ]]; then
    echo "ERROR: Run install.sh as root (e.g., sudo ./install.sh)." >&2
    exit 1
fi

echo "==> [1/7] Installing base packages (Nginx, curl, jq, openssl, mysql-client, ufw, fail2ban)..."
export DEBIAN_FRONTEND=noninteractive
apt-get update -qq
apt-get install -y -qq \
    ca-certificates curl gnupg apt-transport-https lsb-release \
    nginx jq openssl gzip tar unzip ufw fail2ban mysql-client

echo "==> [2/7] Ensuring Java 25 (ARM64/x64) is installed..."
if command -v java >/dev/null 2>&1 && java -version 2>&1 | grep -qE '"25\.|"26\.|"27\.'; then
    echo "    Java 25+ already installed: $(java -version 2>&1 | head -n 1)"
else
    mkdir -p /etc/apt/keyrings
    if [[ ! -f /etc/apt/keyrings/adoptium.asc ]]; then
        curl -fsSL https://packages.adoptium.net/artifactory/api/gpg/key/public \
            -o /etc/apt/keyrings/adoptium.asc
    fi
    CODENAME="$(. /etc/os-release && echo "${VERSION_CODENAME}")"
    ARCH="$(dpkg --print-architecture)"
    echo "deb [signed-by=/etc/apt/keyrings/adoptium.asc] https://packages.adoptium.net/artifactory/deb ${CODENAME} main" \
        > /etc/apt/sources.list.d/adoptium.list
    apt-get update -qq
    apt-get install -y -qq temurin-25-jre
    echo "    Installed Java for ${ARCH}: $(java -version 2>&1 | head -n 1)"
fi

echo "==> [3/7] Creating system user and hardened directories..."
if ! id -u "${APP_USER}" >/dev/null 2>&1; then
    useradd --system --home-dir "${APP_DIR}" --shell /usr/sbin/nologin --user-group "${APP_USER}"
fi

install -d -o "${APP_USER}" -g "${APP_GROUP}" -m 0750 "${APP_DIR}" "${RELEASES_DIR}" "${UPLOADS_DIR}" "${LOG_DIR}"
install -d -o root -g "${APP_GROUP}" -m 0750 "${CONF_DIR}"
install -d -o root -g root -m 0700 "${BACKUP_DIR}"

echo "==> [4/7] Provisioning environment template and backup key (never overwrites existing secrets)..."
if [[ ! -f "${CONF_DIR}/krushimitra.env" ]]; then
    cp "${DEPLOY_ROOT}/env/krushimitra.env.example" "${CONF_DIR}/krushimitra.env"
    chown root:"${APP_GROUP}" "${CONF_DIR}/krushimitra.env"
    chmod 0640 "${CONF_DIR}/krushimitra.env"
    echo "    Created ${CONF_DIR}/krushimitra.env from template. EDIT THIS FILE with real secrets before starting service!"
else
    echo "    Preserving existing ${CONF_DIR}/krushimitra.env"
fi

if [[ ! -f "${CONF_DIR}/backup.key" ]]; then
    openssl rand -base64 48 > "${CONF_DIR}/backup.key"
    chown root:root "${CONF_DIR}/backup.key"
    chmod 0600 "${CONF_DIR}/backup.key"
    echo "    Generated dedicated backup encryption key at ${CONF_DIR}/backup.key (back up this key offline!)."
else
    echo "    Preserving existing ${CONF_DIR}/backup.key"
fi

echo "==> [5/7] Installing systemd service unit..."
cp "${DEPLOY_ROOT}/systemd/krushimitra.service" /etc/systemd/system/krushimitra.service
chmod 0644 /etc/systemd/system/krushimitra.service
systemctl daemon-reload
systemctl enable krushimitra.service >/dev/null 2>&1 || true

echo "==> [6/7] Installing Nginx site configuration..."
if [[ ! -f /etc/nginx/sites-available/krushimitra.conf ]]; then
    cp "${DEPLOY_ROOT}/nginx/krushimitra.conf" /etc/nginx/sites-available/krushimitra.conf
    ln -sfn /etc/nginx/sites-available/krushimitra.conf /etc/nginx/sites-enabled/krushimitra.conf
    rm -f /etc/nginx/sites-enabled/default
    echo "    Installed /etc/nginx/sites-available/krushimitra.conf (update domain & TLS cert path before reloading Nginx)."
else
    echo "    Preserving existing /etc/nginx/sites-available/krushimitra.conf"
fi
install -d -m 0755 /var/www/certbot

echo "==> [7/7] Configuring UFW firewall (22, 80, 443 only) and Fail2Ban..."
ufw --force reset >/dev/null 2>&1 || true
ufw default deny incoming >/dev/null
ufw default allow outgoing >/dev/null
ufw allow 22/tcp comment 'SSH' >/dev/null
ufw allow 80/tcp comment 'HTTP Redirect' >/dev/null
ufw allow 443/tcp comment 'HTTPS' >/dev/null
ufw --force enable >/dev/null

systemctl enable fail2ban >/dev/null 2>&1 || true
systemctl restart fail2ban >/dev/null 2>&1 || true

echo ""
echo "Installation complete!"
echo "Next manual steps:"
echo "  1. Edit ${CONF_DIR}/krushimitra.env with TiDB/MySQL credentials, JWT_SECRET, DOCUMENT_ENCRYPTION_KEY, and domain."
echo "  2. Update server_name and SSL cert paths in /etc/nginx/sites-available/krushimitra.conf and run: sudo nginx -t && sudo systemctl reload nginx"
echo "  3. Deploy your built JAR via: sudo ${SCRIPT_DIR}/deploy.sh /path/to/krushi-mitra-0.0.1-SNAPSHOT.jar"
