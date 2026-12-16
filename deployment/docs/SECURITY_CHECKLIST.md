# Krushi Mitra — Production Security Audit & Hardening Checklist

## 1. Security Controls Audited in Existing Codebase

| Control | Current Implementation | Audit Finding & Production Configuration |
|---|---|---|
| **JWT Expiration & Refresh** | `JwtTokenProvider`: HS256 signed with `JWT_SECRET` (>=32 bytes required in prod; startup fails if missing/short). `JWT_EXPIRATION_MS` defaults to `86400000` (24h). No refresh token endpoint exists. | Use `openssl rand -base64 48` for `JWT_SECRET`. Consider lowering `JWT_EXPIRATION_MS` (e.g., `28800000` = 8h) for stricter API sessions. |
| **Password Hashing** | `SecurityConfig.passwordEncoder()`: `BCryptPasswordEncoder(12)`. Strong password regex enforced on registration & password change. | Verified strong (cost factor 12). |
| **Login Rate Limiting** | `AuthRateLimitFilter`: per-IP sliding window (30 req/min default) + `AuthenticationEventListener`: locks account for 15 min after 5 failed attempts. | Expanded `AuthRateLimitFilter` to cover `/api/auth/tenant/register`, `/api/auth/reset-password`, `/auth/register/*`, `/auth/reset-password`. Nginx `limit_req_zone` (`10r/m`, burst 10) added as Layer-7 defense; `server.address=127.0.0.1` prevents `X-Forwarded-For` spoofing. |
| **CSRF Configuration** | Web UI chain uses `CookieCsrfTokenRepository.withHttpOnlyFalse()` + `CsrfCookieFilter`; `/api/**` chain uses stateless JWT (`csrf.disable()`). | Appropriate for dual session/JWT architecture. |
| **CORS Configuration** | `WebMvcConfig`: `/api/**` uses `CORS_ALLOWED_ORIGINS` (defaults to localhost in dev). | `application-production.properties` binds `CORS_ALLOWED_ORIGINS` to `${APP_BASE_URL}` (no wildcard `*`). |
| **SQL Injection** | All repositories use Spring Data JPA derived methods or parameterized JPQL (`@Query`). Zero native SQL string concatenation. | Verified safe. |
| **File Upload Restrictions** | `SecureDocumentStorageService` & `SecureImageStorageService`: 5 MB max, MIME + magic-byte validation (`PDF`, `JPEG`, `PNG`), image dimension decoding (`ImageIO`), UUID filenames, path-traversal `normalize().startsWith(uploadRoot)` check, private non-webroot storage, AES-256-GCM encryption for docs/receipts, tenant+owner DB authorization before download. | Verified strong. Never expose `/opt/krushimitra/uploads` via Nginx. |
| **Secrets Management** | `.gitignore` excludes `application-local.properties`, `.env*`, `uploads/`. Prod fails fast if `JWT_SECRET` or `DOCUMENT_ENCRYPTION_KEY` is missing. | Store prod secrets only in `/etc/krushimitra/krushimitra.env` (`chmod 0640 root:krushimitra`) and `backup.key` (`chmod 0600 root:root`). |
| **HTTPS & Cookies** | `server.forward-headers-strategy=framework`. | `application-production.properties` sets `session.cookie.http-only=true`, `secure=true`, `same-site=lax`. Nginx enforces TLS 1.2/1.3 + HSTS + HTTP->HTTPS redirect; Cloudflare set to `Full (strict)`. |
| **SSH Security** | VM level. | Disable password auth (`PasswordAuthentication no`), disable root login (`PermitRootLogin no`), use Ed25519 SSH keys + `fail2ban`. |
| **Firewall** | VM + Cloud NSG level. | `install.sh` configures UFW: deny incoming except `22/tcp`, `80/tcp`, `443/tcp`. Port `8080` is bound to `127.0.0.1` only. |
| **Actuator Exposure** | Only `health,info` exposed (`show-details=when_authorized`). | Nginx blocks `/actuator/*` except `/actuator/health`. Keep `/actuator/info` internal only. |
| **Database Network Access** | JDBC over public internet to TiDB Cloud Starter. | `sslMode=VERIFY_IDENTITY&tlsVersions=TLSv1.2,TLSv1.3&allowPublicKeyRetrieval=false`. Restrict TiDB Cloud IP allowlist to the OCI VM's static public IP! |
| **Audit Logs** | `AuditLogServiceImpl` persists tenant-scoped security/domain events (`LOGIN_SUCCESS`, `LOGIN_FAILED`, `ACCOUNT_LOCKED`, uploads, admin actions). | Retain and periodically archive `audit_logs` to avoid unbounded growth on 5 GiB free tier. |

## 2. Pre-Go-Live Verification Checklist

- [ ] `JWT_SECRET` and `DOCUMENT_ENCRYPTION_KEY` are unique 48-byte random values (not placeholders).
- [ ] `BACKUP_ENCRYPTION_KEY` (`/etc/krushimitra/backup.key`) is backed up offline in a password manager.
- [ ] OCI Security List / NSG allows only TCP `22`, `80`, `443` (never `8080`, `3306`, `4000`).
- [ ] TiDB Cloud IP Allowlist restricts connections strictly to the OCI VM's public IP.
- [ ] Cloudflare SSL/TLS mode is set to **Full (strict)**.
- [ ] SSH `PasswordAuthentication no` and `PermitRootLogin no` verified in `/etc/ssh/sshd_config`.
- [ ] `ADMIN_BOOTSTRAP_PASSWORD` removed from `krushimitra.env` after initial admin creation (or kept strong; `AdminBootstrapRunner` skips if an admin already exists).
- [ ] `backup.sh` and `restore.sh --verify-only` executed and passed.
