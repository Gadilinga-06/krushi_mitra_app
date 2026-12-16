# Krushi Mitra — Multi-Tenant AgriTech SaaS Platform

Krushi Mitra is a production-ready, multi-tenant AgriTech SaaS web and REST API platform built with **Spring Boot 4.2**, **Java 25+**, **MySQL 8 + Flyway**, **Spring Security**, and **Thymeleaf + Bootstrap 5** to support Indian farmers, agricultural advisors, and Farmer Producer Organizations (FPOs).

---

## 1. Core Capabilities

- **Three Personas & RBAC (`ROLE_FARMER`, `ROLE_ADVISOR`, `ROLE_ADMIN`)**
  - **Farmers:** Mobile number + strong password login, farm & field management, crop cycle tracking, labour/inventory/equipment operations (`/farmer/operations`), weather forecasts, live APMC market prices, AI-assisted crop disease identification (with mandatory advisor-review disclaimer), government schemes & eligibility matching, multilingual voice assistant (`kn`, `en`, `hi`, `te`, `ta`), farm finance ledger with encrypted receipt uploads, and notification preferences.
  - **Agricultural Advisors:** Email verification + Admin approval workflow, farmer query inbox, disease review guidance, and agricultural knowledge articles.
  - **Administrators:** Platform and tenant user management, advisor approvals, crop/commodity/disease/scheme catalog management, audit logs, and SaaS subscription & quota governance.
- **Multi-Tenant SaaS Architecture (`com.krushimitra.multitenancy`)**
  - Tenant isolation enforced across HTTP filters (`TenantContextFilter`, `AuthenticatedTenantSyncFilter`), services (`TenantIsolationGuard`), and repositories.
  - Public FPO/Organization self-onboarding (`/auth/register/tenant`), plan quota enforcement (`maxFarmers`, `maxAdvisors`, `maxFarmsPerFarmer`, `maxAiScansPerMonth`, `voiceAssistantEnabled`), tenant JSON settings, and automated subscription lifecycle scheduling (`SubscriptionLifecycleScheduler`).
- **Security & PWA**
  - Dual security chains in `SecurityConfig`: stateless JWT (`/api/**`) and stateful session + cookie-backed CSRF (`CookieCsrfTokenRepository`) for Thymeleaf pages.
  - BCrypt (strength 12) password hashing, login lockout, AES-256 encrypted receipt storage (`SecureDocumentStorageService`), security response headers, and PWA manifest (`/manifest.webmanifest`).

---

## 2. Architecture & Package Structure

Base package: `com.krushimitra`

| Package | Responsibility |
| --- | --- |
| `controller` | MVC Thymeleaf controllers and `/api/**` REST controllers |
| `service` / `service.impl` | Service interfaces and transactional business logic |
| `repository` | Spring Data JPA repositories with tenant-scoped queries |
| `dto` / `mapper` | Request/response DTOs and entity-to-DTO mappers |
| `entity` | JPA entities (`BaseEntity`, `TenantAwareEntity`) |
| `security` | `SecurityConfig`, `JwtTokenProvider`, `JwtAuthenticationFilter`, `CustomUserDetailsService` |
| `multitenancy` | `TenantContext`, `TenantResolverService`, `TenantIsolationGuard` |
| `integration` | Open-Meteo, IMD, data.gov.in APMC, Plant.id, HuggingFace, MyScheme, Gemini LLM, SMTP, SMS |
| `scheduler` | `ExternalDataSyncScheduler`, `CropReminderScheduler`, `SchemeReminderScheduler`, `SmartAlertScheduler`, `SubscriptionLifecycleScheduler` |
| `config` / `exception` / `constants` / `utils` | App properties, CORS/locale MVC config, global exception handler, phone/date/encryption helpers |

---

## 3. Database & Flyway Migrations

Migrations live under `src/main/resources/db/migration` (`V1` through `V11`):

- `V1__init_schema.sql`: Core multi-tenant tables (`tenants`, `subscription_plans`, `subscriptions`, `users`, `roles`, `farms`, `fields`, `crops`, `crop_cycles`, `market_prices`, `weather_records`, `disease_records`, `government_schemes`, `farmer_expenses`, `labour_records`, `inventory`, `equipment`, `notifications`, `audit_logs`)
- `V2__seed_core_reference_data.sql`: Default `DEFAULT_PLATFORM` tenant, `FREE_FARMER` / `FPO_STANDARD` / `ENTERPRISE_AGRI` plans, and RBAC roles
- `V3__auth_tokens_and_security.sql`: Verification & password-reset tokens
- `V4`–`V9`: Dashboards, farm/crop enhancements, weather/APMC market sync, disease catalog/AI configs, schemes & eligibility documents, financial management & notification center
- `V10__phase10_tenant_and_subscription_enhancements.sql`: Subscription expiry reminder tracking and lifecycle index
- `V11__add_chilli_crop_and_disease_reference.sql`: Chilli crop guidance and Chilli Leaf Curl / Anthracnose reference entries

All schema tables including `labour_records`, `inventory`, and `equipment` are wired to Spring Data JPA entities, services, REST APIs, and Thymeleaf views.

---

## 4. Local Development Setup

### Prerequisites
- **Java 25+** (tested with JDK 27)
- **MySQL 8.0+** (or MySQL Workbench)
- **Maven** (or included `./mvnw` / `mvnw.cmd`)

### Run Locally
1. Ensure MySQL is running on `localhost:3306`.
2. Supply local secrets using **either** Eclipse Run Configuration environment variables (`DB_USERNAME`, `DB_PASSWORD`, `ADMIN_BOOTSTRAP_EMAIL`, `ADMIN_BOOTSTRAP_PASSWORD`, `DOCUMENT_ENCRYPTION_KEY`, `JWT_SECRET`) **or** by copying `application-local.properties.example` to a git-ignored `application-local.properties` file in the project root:
   ```properties
   DB_USERNAME=root
   DB_PASSWORD=<YOUR_MYSQL_PASSWORD>
   ADMIN_BOOTSTRAP_EMAIL=<YOUR_LOCAL_ADMIN_EMAIL>
   ADMIN_BOOTSTRAP_PASSWORD=<YOUR_LOCAL_ADMIN_PASSWORD>
   DOCUMENT_ENCRYPTION_KEY=<YOUR_LOCAL_ENCRYPTION_SECRET>
   ```
3. Run `KrushiMitraApplication` from Eclipse (or `./mvnw spring-boot:run`). Flyway automatically runs `V1`–`V11`.
4. Open `http://localhost:8080`:
   - **Sign In (`/auth/login`):** Three role cards (`Farmer` via Mobile + Password, `Agricultural Advisor` via Email + Password, `Admin` via Administrator Email + Password).
   - **Farmer Registration (`/auth/register/farmer`):** Mobile number, strong password (`8+` chars with upper/lower/digit/symbol), location details, and Terms acceptance (no OTP required; `mobile_verified` remains `false` without SMS verification).
   - **Advisor Registration (`/auth/register/advisor`):** Email, optional mobile, qualification/specialization; requires email verification (`[DEV-ONLY EMAIL]` link in console when SMTP is unconfigured) and Admin approval before sign-in is enabled.
   - **Admin Authentication & Bootstrap:** Admin accounts cannot be publicly registered; the first admin is provisioned via `ADMIN_BOOTSTRAP_EMAIL` / `ADMIN_BOOTSTRAP_PASSWORD` on startup when no `ROLE_ADMIN` exists, or via **FPO / Tenant Onboarding (`/auth/register/tenant`)**.
   - **Password Recovery (`/auth/forgot-password`):** Uses time-limited one-time email reset tokens for Advisors, Admins, and Farmers with a registered email. *Limitation:* Farmers registered without an email address must contact their Tenant/Platform Administrator because SMS OTP recovery is retired.
   - **Removed OTP Endpoints:** `/auth/farmer/send-otp`, `/auth/farmer/verify-otp`, `/api/auth/farmer/send-otp`, and `/api/auth/farmer/verify-otp` are permanently disabled and return `404`.
   - **Optional Local Video Asset:** Place a licensed agricultural `.mp4` clip at `src/main/resources/static/videos/farm-background.mp4`; `/images/login-farm-sunrise.jpg` serves automatically as poster and reduced-motion/offline fallback.

---

## 5. REST API Overview

All `/api/**` endpoints return `ApiResponse<T>` JSON. Authenticated routes require `Authorization: Bearer <jwt>`.

| Group | Key Endpoints |
| --- | --- |
| **Health & Public Auth** | `GET /api/health`, `GET /v3/api-docs`, `GET /api-docs`, `GET /api/auth/plans`, `POST /api/auth/tenant/register`, `POST /api/auth/farmer/register`, `POST /api/auth/advisor/register`, `GET /api/auth/verify-email`, `POST /api/auth/login`, `POST /api/auth/forgot-password`, `POST /api/auth/reset-password`, `GET /api/auth/me` |
| **Farmer, Farms & Operations** | `GET /api/farmer/dashboard`, `GET/PUT /api/farmer/profile`, `POST /api/farmer/profile/password`, `POST/GET/PUT /api/farmer/farms`, `GET /api/farmer/crops/recommendations`, `GET/POST /api/farmer/cycles`, `GET /api/farmer/reports`, `GET/POST/PATCH/DELETE /api/farmer/operations/**` |
| **Weather & Market** | `GET /api/farmer/weather`, `GET /api/farmer/weather/history`, `GET /api/farmer/market-prices`, `GET /api/farmer/market-prices/history`, `POST /api/admin/weather/sync`, `POST /api/admin/market-prices/sync` |
| **Disease AI & Schemes** | `GET/POST /api/farmer/diseases/**`, `GET/POST/DELETE /api/farmer/schemes/**`, `POST /api/admin/schemes/sync` |
| **Voice, Finance & Alerts** | `POST /api/farmer/assistant/query`, `POST /api/farmer/assistant/confirm`, `GET/POST/PUT/DELETE /api/farmer/finance/**`, `GET /api/farmer/finance/export.pdf`, `GET/POST /api/farmer/notifications/**` |
| **Advisor** | `GET /api/advisor/stats`, `GET/PUT /api/advisor/profile`, `GET/POST /api/advisor/queries/**`, `GET/POST /api/advisor/diseases/**`, `GET/POST /api/advisor/articles/**`, `POST /api/advisor/availability`, `GET /api/advisor/farmers` |
| **Admin & SaaS Tenants** | `GET /api/admin/stats`, `GET/POST /api/admin/users/**`, `GET/POST /api/admin/advisors/**`, `GET/POST/PUT /api/admin/tenants/**`, `GET/POST /api/admin/plans`, `GET/POST /api/admin/subscriptions/**`, `GET/POST /api/admin/crops`, `GET/POST /api/admin/commodities`, `GET/POST /api/admin/announcements`, `GET /api/admin/audits` |

Full endpoint details are documented in [`API_REFERENCE.md`](API_REFERENCE.md).

---

## 6. Production Deployment (Render + Managed MySQL)

1. Provision a Managed **MySQL 8** database and collect `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD`.
2. Deploy using the included [`render.yaml`](render.yaml) and [`Dockerfile`](Dockerfile) (`SPRING_PROFILES_ACTIVE=prod`, health check `/actuator/health`).
3. Set required production environment variables:
   - `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`
   - `APP_BASE_URL` (e.g., `https://krushi-mitra.onrender.com`)
   - `CORS_ALLOWED_ORIGINS` (comma-separated allowed origins)
   - `JWT_SECRET` (at least 32 bytes)
   - `DOCUMENT_ENCRYPTION_KEY` (required in `prod` so encrypted receipts survive restarts)
   - `ADMIN_BOOTSTRAP_EMAIL`, `ADMIN_BOOTSTRAP_PASSWORD` (first boot only)
   - Optional external integrations: `MAIL_*`, `SMS_API_*`, `WEATHER_*`, `DATA_GOV_API_KEY`, `DISEASE_*`, `MYSCHEME_*`, `ASSISTANT_LLM_*`

---

## 7. Running Tests

```powershell
$env:JAVA_HOME='C:\Program Files\Java\jdk-27.0.1.1'
.\mvnw.cmd test
```
