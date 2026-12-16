# Krushi Mitra — Backup & Disaster Recovery Runbook

## 1. Backup Strategy

Never rely solely on a managed database provider's automatic snapshots (especially on free tiers). Krushi Mitra implements independent, encrypted, verified daily backups covering **both**:
1. **Database export** (`mysqldump` over TLS `VERIFY_IDENTITY` -> `gzip` -> AES-256-CBC PBKDF2 `.sql.gz.enc` + `.sha256`)
2. **Private filesystem uploads** (`/opt/krushimitra/uploads` containing AES-256-GCM encrypted scheme documents, finance receipts, and crop disease photos -> `.tar.gz.enc` + `.sha256`)

## 2. Encryption Keys & Separation of Duties

- **`DOCUMENT_ENCRYPTION_KEY`** (in `/etc/krushimitra/krushimitra.env`): Used by the Spring Boot app (`SecureDocumentStorageService`) to encrypt uploaded scheme documents and receipts at rest.
- **`BACKUP_ENCRYPTION_KEY`** (in `/etc/krushimitra/backup.key`, `chmod 0600`): Separate key used exclusively by `backup.sh` and `restore.sh` to encrypt database and upload archives.
- **Critical Rule:** Store an offline copy of **both** `/etc/krushimitra/backup.key` and `DOCUMENT_ENCRYPTION_KEY` in a secure password manager. If you lose `backup.key`, backups cannot be decrypted.

## 3. Offsite Zero-Cost Backup Copy

`backup.sh` supports `rclone` via `BACKUP_OFFSITE_REMOTE` in `/etc/krushimitra/krushimitra.env`:
- **Option A — Cloudflare R2 (10 GB/month free):**
  ```bash
  sudo apt-get install -y rclone
  rclone config   # create S3 remote named 'r2' with R2 endpoint
  # In /etc/krushimitra/krushimitra.env:
  BACKUP_OFFSITE_REMOTE=r2:krushimitra-backups
  ```
- **Option B — Google Drive (15 GB free):**
  Configure an `rclone` `gdrive` remote and set `BACKUP_OFFSITE_REMOTE=gdrive:krushimitra-backups`.

## 4. Verification & Retention Safeguards

`deployment/scripts/backup.sh` enforces:
1. Checks `Dump completed` marker in raw SQL export.
2. Encrypts and writes `.sha256` checksum.
3. Immediately verifies checksum, decrypts to temporary directory, runs `gzip -t`, and confirms `CREATE TABLE` presence **before** deleting any older backup.
4. Enforces `BACKUP_RETENTION_DAYS=30`, while explicitly refusing to delete the last remaining local DB or uploads backup.
5. Logs all runs and failures to `/var/log/krushimitra/backup.log` and syslog (`logger -t krushimitra-backup -p user.err`).

## 5. Monthly Restore Drill (Mandatory Verification)

Test restoring into a separate verification database without touching production:

```bash
# 1. Verify decryption, checksum, and SQL structure only (no DB writes):
sudo /opt/krushimitra/deploy/scripts/restore.sh --verify-only \
  /var/backups/krushimitra/db/krushimitra-YYYYMMDD-HHMMSS.sql.gz.enc

# 2. Full restore test into a disposable verification database:
sudo /opt/krushimitra/deploy/scripts/restore.sh \
  --target-db krushi_mitra_restore_test \
  /var/backups/krushimitra/db/krushimitra-YYYYMMDD-HHMMSS.sql.gz.enc

# 3. Validate row counts and drop temporary restore DB:
mysql --host="$DB_HOST" --port="${DB_PORT:-4000}" --user="$DB_USERNAME" --ssl-mode=VERIFY_IDENTITY -p \
  -e "SELECT COUNT(*) FROM krushi_mitra_restore_test.users; DROP DATABASE krushi_mitra_restore_test;"
```
