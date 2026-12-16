# Krushi Mitra — Zero-Cost Cloud Deployment Guide

## 1. Target Zero-Cost Cloud Architecture (₹0/month)

```
Internet Users (Farmers / Advisors / Admins)
   │  HTTPS (TLS 1.3)
   ▼
Cloudflare Free (DNS + Proxy + DDoS Protection + Universal SSL / Origin CA)
   │  HTTPS (TLS 1.2/1.3, Full Strict)
   ▼
Oracle Cloud Always Free VM (Ubuntu 24.04 ARM64 — Ampere A1)
   ├── UFW Firewall (Inbound ONLY: 22/tcp, 80/tcp, 443/tcp)
   ├── Nginx Reverse Proxy (443 -> 127.0.0.1:8080, rate limits, security headers)
   ├── systemd Service: krushimitra.service (user: krushimitra, 127.0.0.1:8080)
   │     ├── Java 25 Spring Boot 4.2.0 (Thymeleaf + REST API + Flyway + HikariCP)
   │     └── /opt/krushimitra/uploads (AES-256-GCM encrypted docs & receipts + leaf photos)
   └── Daily Cron -> backup.sh -> /var/backups/krushimitra (AES-256) -> rclone Offsite (R2/GDrive)
   │
   │  Outbound MySQL TLS (4000/tcp, sslMode=VERIFY_IDENTITY)
   ▼
TiDB Cloud Starter (MySQL-compatible serverless DB, ₹0/month)
  (or Alternative: MySQL 8.4 LTS on the same OCI Ampere A1 VM if TiDB DDL compatibility issues occur)
```

## 2. Actual Free-Tier Quotas & Hardware Limits

| Component | Free-Tier Allowance (Verified Limits) | Practical Notes & Risks |
|---|---|---|
| **Oracle Cloud Always Free (Ampere A1)** | **2 OCPUs, 12 GB RAM** (`VM.Standard.A1.Flex`), up to 200 GB block volume total per tenancy | Home region capacity can be scarce during provisioning ("Out of host capacity"). If unavailable, `VM.Standard.E2.1.Micro` (1 OCPU, 1 GB RAM) works with `-Xms256m -Xmx512m` + 2 GB swap. |
| **TiDB Cloud Starter** | Up to 5 free clusters/org; **5 GiB OLTP row storage**, **5 GiB OLAP**, **50M Request Units (RUs)/month**, **400 concurrent connections**, **340s idle timeout** | Exhausting 5 GiB storage or 50M RUs immediately **denies new connections** until next monthly reset or paid limit. Idle connections drop at 340s (HikariCP `max-lifetime` is set to 300s). |
| **Cloudflare Free** | Free authoritative DNS, Universal SSL, Origin CA certificates, basic DDoS & WAF rules, 100 MB max upload body | Enforce `Full (strict)` SSL mode with Origin CA cert on Nginx. |
| **Cloudflare R2 (Offsite Backups)** | 10 GB/month free storage, 1M Class A ops, 10M Class B ops | Requires payment method on file for verification (stays ₹0 if <10 GB). Alternative without card: Google Drive (15 GB free) via `rclone`. |
| **GitHub Free** | Unlimited public/private repos, **2,000 CI/CD minutes/month** for private repos (unlimited for public) | Use `workflow_dispatch` + `production` environment approval for controlled deployments. |

> **Capacity Disclaimer:** Configuration targets **up to 100 registered initial users** conservatively (`HikariCP max=5`, `Tomcat max-threads=40`). Do **not** claim 100 simultaneous concurrent active users without running an actual load test against your provisioned VM and database.

## 3. Prerequisites

1. Oracle Cloud Infrastructure (OCI) account + Ubuntu 22.04 or 24.04 **ARM64** (`aarch64`) VM provisioned.
   - **OCI Security List / NSG Ingress Rules**: Allow TCP `22` (restrict to your IP if static), `80`, and `443` ONLY. **Never open `8080`, `3306`, or `4000` publicly.**
2. TiDB Cloud Starter cluster created (note host, port `4000`, username, password, database `krushi_mitra`).
3. Domain DNS managed by Cloudflare (proxy enabled / orange cloud after TLS is verified).

## 4. Step-by-Step Deployment

### Step 1: Build the Production JAR Locally or via GitHub Actions

```bash
# On local machine (Java 25+ required) or via GitHub Actions (.github/workflows/ci-cd.yml):
./mvnw -B clean verify
./mvnw -B package -DskipTests
```

### Step 2: Copy Deployment Bundle & JAR to the VM

```bash
scp -r deployment ubuntu@<VM_IP>:/tmp/deployment
scp target/krushi-mitra-0.0.1-SNAPSHOT.jar ubuntu@<VM_IP>:/tmp/krushi-mitra.jar
```

### Step 3: Run Idempotent Server Installer (First Time or Updates)

```bash
ssh ubuntu@<VM_IP>
sudo mkdir -p /opt/krushimitra/deploy
sudo cp -r /tmp/deployment/* /opt/krushimitra/deploy/
sudo chmod +x /opt/krushimitra/deploy/scripts/*.sh
sudo /opt/krushimitra/deploy/scripts/install.sh
```

### Step 4: Configure Secrets in `/etc/krushimitra/krushimitra.env`

```bash
# Generate strong random 48-byte secrets:
openssl rand -base64 48   # use for JWT_SECRET
openssl rand -base64 48   # use for DOCUMENT_ENCRYPTION_KEY

sudo nano /etc/krushimitra/krushimitra.env
```

Verify:
- `SPRING_PROFILES_ACTIVE=production`
- `DB_HOST`, `DB_PORT=4000`, `DB_NAME=krushi_mitra`, `DB_USERNAME`, `DB_PASSWORD`, `DB_SSL_MODE=VERIFY_IDENTITY`
- `DB_EXTRA_PARAMS=&sessionVariables=tidb_enable_noop_functions=ON` (for TiDB Cloud Starter; leave empty for MySQL 8.4)
- `JWT_SECRET`, `DOCUMENT_ENCRYPTION_KEY`, `ADMIN_BOOTSTRAP_USERNAME`, `ADMIN_BOOTSTRAP_PASSWORD`
- `APP_BASE_URL=https://<your-domain>` and `CORS_ALLOWED_ORIGINS=https://<your-domain>`

### Step 5: Configure TLS & Nginx

1. Place Cloudflare Origin CA certificate/key at `/etc/ssl/cloudflare/krushimitra.pem` and `.key` (`chmod 600` on `.key`), OR run Certbot for Let's Encrypt.
2. Update `server_name` and `ssl_certificate` paths in `/etc/nginx/sites-available/krushimitra.conf`.
3. Test and reload Nginx:
   ```bash
   sudo nginx -t && sudo systemctl reload nginx
   ```

### Step 6: Pre-Check TiDB Migrations & Deploy Application

Before starting the app for the first time against TiDB Cloud Starter, read [DATABASE_MIGRATION.md](./DATABASE_MIGRATION.md) and verify `V1`–`V11` compatibility.

Then deploy the JAR:
```bash
sudo /opt/krushimitra/deploy/scripts/deploy.sh /tmp/krushi-mitra.jar
rm -f /tmp/krushi-mitra.jar
```

### Step 7: Verify Application & Database Connectivity

```bash
sudo /opt/krushimitra/deploy/scripts/health-check.sh
sudo journalctl -u krushimitra.service -n 100 --no-pager
curl -fsS https://<your-domain>/api/health
curl -fsS https://<your-domain>/actuator/health
```

### Step 8: Enable Daily Encrypted Backups

```bash
# Run an immediate test backup & verification:
sudo /opt/krushimitra/deploy/scripts/backup.sh

# Install daily cron at 02:30 IST (21:00 UTC):
echo "0 21 * * * root /opt/krushimitra/deploy/scripts/backup.sh" | sudo tee /etc/cron.d/krushimitra-backup
sudo chmod 644 /etc/cron.d/krushimitra-backup
```

## 5. Rollback Procedure

`deploy.sh` keeps the last 5 JAR releases in `/opt/krushimitra/releases/` and automatically rolls back if post-deploy health checks fail. To roll back manually at any time:

```bash
sudo /opt/krushimitra/deploy/scripts/deploy.sh --rollback
```

> Note: If a future release adds a schema migration (`V12+`), always restore from the pre-deploy encrypted database backup (`restore.sh`) if schema rollback is required.
