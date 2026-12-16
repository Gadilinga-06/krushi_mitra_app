# Krushi Mitra — Milestone 1: Critical Stabilization Report

**Date:** 2026-12-06  
**Source of Truth:** `KRUSHI_MITRA_COMPLETE_PROJECT_STATUS_AUDIT.md` (`KM-P0-01` – `KM-P0-06`)  
**Scope:** Milestone 1 critical stabilization fixes only. Flyway migrations `V1`–`V11` remain completely untouched; Milestone 2 (Login Redesign / OTP Removal) and later milestones remain out of scope for this deliverable.

---

## 1. Issues Fixed

### `KM-P0-01` — Mobile/Password Login Brute-Force Protection & Enumeration Hardening
- **Root Cause:** Failed mobile/password authentication attempts were not normalized or looked up by mobile number inside `AuthenticationEventListener`, allowing repeated failed attempts on mobile logins to bypass brute-force lockout counters while email logins were tracked separately. In addition, REST login exception handling could vary across `AuthenticationException` subclasses.
- **Fix Applied:**
  - Added shared non-throwing `PhoneNumberUtils.normalizeMobileOrRaw(String)` and updated `CustomUserDetailsService` and `AuthenticationEventListener` to share the same canonical identifier normalization.
  - Updated `AuthenticationEventListener` (`findUserByIdentifier(String, Long)`) with null-safe `event.getAuthentication()` handling: inputs containing `@` resolve via case-insensitive email lookup, while non-email inputs normalize via `PhoneNumberUtils.normalizeMobileOrRaw` and resolve via mobile number lookup across tenant-scoped and global queries.
  - Bounded `maxLoginAttempts` and `lockDurationMinutes` with `Math.max(..., 1)` so failed mobile and email logins consistently increment `failedLoginAttempts`, trigger `lockedUntil`, and emit `LOGIN_FAILED` / `ACCOUNT_LOCKED` audit logs.
  - Wrapped `AuthServiceImpl.loginWithEmailAndPassword` in `try/finally` to restore/clear `TenantContext`.
  - Added `@ExceptionHandler(AuthenticationException.class)` to `GlobalExceptionHandler` returning uniform HTTP `401 Unauthorized` (`"Invalid credentials."`) without exposing account existence or lock state.

### `KM-P0-02` — Tenant Filter Exception Handling & Structured `401`/`403` Responses
- **Root Cause:** Tenant resolution and JWT servlet filters (`TenantContextFilter`, `JwtAuthenticationFilter`) could allow `TenantIsolationException`, `ResourceNotFoundException`, or unexpected runtime exceptions to bubble out of the security filter chain before MVC exception handling, risking unhandled HTTP `500` responses, stack trace leakage, or stale `TenantContext` state.
- **Fix Applied:**
  - Updated `TenantResolverService.resolveActiveTenantById(Long)` to guard `null` tenant IDs with `TenantIsolationException`.
  - Created package-private filter helper `SecurityFilterErrorWriter` (using Spring Boot 4.2 Jackson 3 `tools.jackson.databind.ObjectMapper`, keeping all existing `@WebMvcTest` filter imports compatible without adding new bean constructor parameters) to emit structured `401`/`403` JSON (`success=false`, `status`, `error`, `message`, `path`, `timestamp`) for `/api/**` and JSON `Accept` requests, and HTML-escaped error responses for browser requests.
  - Updated `TenantContextFilter` to catch `TenantIsolationException`, `ResourceNotFoundException`, and unexpected `RuntimeException`, clear `SecurityContextHolder` and `TenantContext`, write structured `403` errors, and guarantee `TenantContext.clear()` in `finally`.
  - Updated `JwtAuthenticationFilter` to reject empty `Bearer` headers (`401`), missing `tenantId` JWT claims (`401`), `TenantIsolationException` (`403`), `ResourceNotFoundException | UsernameNotFoundException | JwtException | IllegalArgumentException` (`401`), and inactive/locked principals (`403`), while restoring/clearing `TenantContext` in `finally`.
  - Wrapped `AuthenticatedTenantSyncFilter` execution in `try/finally` to restore/clear `TenantContext`.

### `KM-P0-03` — Weather Smart-Alert `NullPointerException` & Past-Forecast Guard
- **Root Cause:** In `SmartAlertScheduler.evaluateFreshWeatherAlerts()`, even when a resolved fallback district/state was computed from a farmer's active farm, subsequent lookups and notification formatting still dereferenced `prof.getDistrict()` and `prof.getState()` directly on potentially `null` `FarmerProfile` objects.
- **Fix Applied:**
  - Guarded `activeFarms != null` and trimmed candidate `state` and `district` strings.
  - Replaced `prof.getDistrict()` / `prof.getState()` references after fallback resolution with the resolved local `district` and `state` variables.
  - Skipped farmers cleanly when neither `FarmerProfile` nor active farms supply a valid non-blank district and state (no false alerts generated).
  - Skipped past-dated forecast records (`obs.getForecastDate().isBefore(DateTimeUtils.todayIst())`) and applied safe non-null defaults for `weatherCondition` and `forecastDate`.

### `KM-P0-04` — Admin Market-Price Synchronization Authorization & UI Integration
- **Root Cause:** Market price synchronization endpoints lived under `/farmer/market-prices/sync` and `/api/farmer/market-prices/sync`, conflicting with `/farmer/**` / `/api/farmer/**` farmer route matchers while declaring `@PreAuthorize("hasRole('ADMIN')")`.
- **Fix Applied:**
  - Relocated Admin synchronization to `POST /admin/market-prices/sync` (`MarketPriceController`, `@PreAuthorize("hasRole('ADMIN')")`, redirecting to `redirect:/admin/dashboard#agri-section` with flash handling for `ExternalApiException` / `BusinessValidationException`) and `POST /api/admin/market-prices/sync` (`MarketPriceApiController`, `@PreAuthorize("hasRole('ADMIN')")`).
  - Preserved farmer read/filter/compare endpoints (`GET /farmer/market-prices`, `GET /api/farmer/market-prices`, `/compare`, `/filters`) with `@PreAuthorize("hasRole('FARMER')")`.
  - Added explicit `HttpMethod.POST` `.denyAll()` rules in `SecurityConfig` for legacy `/api/farmer/market-prices/sync` and `/farmer/market-prices/sync` ahead of farmer path matchers, while keeping `/admin/**` and `/api/admin/**` gated to `hasRole("ADMIN")`.
  - Added a `"Sync Live APMC Prices"` form posting to `@{/admin/market-prices/sync}` under `#agri-section` in `admin-dashboard.html`, and updated `README.md` and `API_REFERENCE.md`.

### `KM-P0-05` — Removal of Tracked Plaintext Development Credentials
- **Root Cause:** Local MySQL and initial admin bootstrap passwords were stored in plaintext in tracked `src/main/resources/application-dev.properties` and documented verbatim in `README.md`.
- **Fix Applied:**
  - Replaced hardcoded credentials in `src/main/resources/application-dev.properties` with `${DB_URL:...}`, `${DB_USERNAME:root}`, `${DB_PASSWORD:}`, `${ADMIN_BOOTSTRAP_EMAIL:}`, and `${ADMIN_BOOTSTRAP_PASSWORD:}`.
  - Added `spring.config.import=optional:file:./application-local.properties,optional:file:./config/application-local.properties,optional:classpath:application-local.properties` so local Eclipse developers can keep git-ignored local overrides without committing secrets.
  - Added `.env`, `.env.*`, `application-local.properties`, `src/main/resources/application-local.properties`, `config/application-local.properties`, and `uploads/` to `.gitignore`.
  - Added placeholder template `application-local.properties.example` and updated `README.md` with placeholder values and Eclipse setup instructions.
  - Verified zero remaining matches for the removed plaintext DB and bootstrap admin password patterns across `src/main` and root files.

### `KM-P0-06` — Render Uploaded-File Persistence Configuration
- **Root Cause:** Container deployments without a persistent volume lose locally stored crop images and encrypted documents on restart or redeploy.
- **Fix Applied (Static Infrastructure Configuration + Restart Unit Test):**
  - Updated `render.yaml` for Render Starter with a persistent `disk:` block (`name: krushi-mitra-uploads`, `mountPath: /app/uploads`, `sizeGB: 10`), `UPLOAD_DIR: /app/uploads`, and a single-instance scaling note (`Render persistent disks` require single-instance attachment).
  - Updated `Dockerfile` to pin UID/GID `10001:10001` (`appgroup`/`appuser`), set `chmod 750 /app/uploads`, and declare `ENV UPLOAD_DIR=/app/uploads`.
  - Added `SecureImageStorageServiceTest` verifying crop image readability across simulated service restarts sharing `UPLOAD_DIR`.
  - **Verification Boundary:** Live persistence on Render Starter is **not** marked proven here because no live Render deployment was executed in this offline milestone; see Section 5 & Section 6.

---

## 2. Files Modified & Added

### Main Application Code & Templates
- `src/main/java/com/krushimitra/utils/PhoneNumberUtils.java` *(modified)*
- `src/main/java/com/krushimitra/security/CustomUserDetailsService.java` *(modified)*
- `src/main/java/com/krushimitra/security/AuthenticationEventListener.java` *(modified)*
- `src/main/java/com/krushimitra/service/impl/AuthServiceImpl.java` *(modified)*
- `src/main/java/com/krushimitra/exception/GlobalExceptionHandler.java` *(modified)*
- `src/main/java/com/krushimitra/multitenancy/TenantResolverService.java` *(modified)*
- `src/main/java/com/krushimitra/security/SecurityFilterErrorWriter.java` *(added)*
- `src/main/java/com/krushimitra/security/TenantContextFilter.java` *(modified)*
- `src/main/java/com/krushimitra/security/JwtAuthenticationFilter.java` *(modified)*
- `src/main/java/com/krushimitra/security/AuthenticatedTenantSyncFilter.java` *(modified)*
- `src/main/java/com/krushimitra/scheduler/SmartAlertScheduler.java` *(modified)*
- `src/main/java/com/krushimitra/controller/MarketPriceController.java` *(modified)*
- `src/main/java/com/krushimitra/controller/MarketPriceApiController.java` *(modified)*
- `src/main/java/com/krushimitra/security/SecurityConfig.java` *(modified)*
- `src/main/resources/templates/dashboard/admin-dashboard.html` *(modified)*

### Configuration, Deployment & Documentation
- `src/main/resources/application-dev.properties` *(modified)*
- `.gitignore` *(modified)*
- `application-local.properties.example` *(added)*
- `render.yaml` *(modified)*
- `Dockerfile` *(modified)*
- `README.md` *(modified)*
- `API_REFERENCE.md` *(modified)*

### Tests
- `src/test/java/com/krushimitra/config/DevProfileConfigResolutionTest.java` *(added)*
- `src/test/java/com/krushimitra/security/AuthenticationEventListenerTest.java` *(added)*
- `src/test/java/com/krushimitra/security/CustomUserDetailsServiceTest.java` *(added)*
- `src/test/java/com/krushimitra/security/TenantFilterSecurityTest.java` *(added)*
- `src/test/java/com/krushimitra/scheduler/SmartAlertSchedulerTest.java` *(updated)*
- `src/test/java/com/krushimitra/controller/WeatherAndMarketSecurityWebTest.java` *(updated)*
- `src/test/java/com/krushimitra/utils/SecureImageStorageServiceTest.java` *(added)*

---

## 3. Security Improvements

1. **Consistent Account Lockout on Mobile & Email Logins:** Mobile inputs (`+91...`, `91...`, spaces, raw 10-digit numbers) normalize identically during authentication and failed-attempt counting, preventing brute-force bypasses on farmer mobile accounts.
2. **Non-Enumeration Across Auth Failure Flows:** `GlobalExceptionHandler` returns uniform `401 Unauthorized` (`"Invalid credentials."`) for REST authentication failures without revealing locked vs nonexistent accounts; malformed or unknown mobile numbers inside `CustomUserDetailsService` and `AuthenticationEventListener` throw `UsernameNotFoundException` or no-op safely without leaking validation state.
3. **Fail-Closed Multi-Tenant & JWT Servlet Filtering:** `TenantContextFilter`, `JwtAuthenticationFilter`, and `AuthenticatedTenantSyncFilter` always clear `SecurityContextHolder` / `TenantContext` on errors or completion (`finally`), block `null`/unknown/suspended tenants and inactive/locked JWT principals with structured `401`/`403` payloads, and prevent exception propagation or stack-trace exposure.
4. **Role Isolation for APMC Market Data Sync:** `POST /admin/market-prices/sync` and `POST /api/admin/market-prices/sync` require `ROLE_ADMIN`; legacy `/farmer/market-prices/sync` and `/api/farmer/market-prices/sync` `POST` routes are explicitly denied in `SecurityConfig`; farmer read/compare/filter routes remain intact.
5. **Credential Hygiene & Container Hardening:** Plaintext local DB and bootstrap admin passwords are eliminated from Git-tracked files (`application-local.properties` git-ignored); container storage runs under pinned UID/GID `10001:10001` (`chmod 750 /app/uploads`).
6. **Schema Integrity:** All 11 Flyway migrations (`V1`–`V11`) remain unmodified.

---

## 4. Tests Added & Updated

| Test Class | Methods Verified | Coverage Focus |
|---|---|---|
| `AuthenticationEventListenerTest` *(new, 4 tests)* | `failedMobileLoginCountsAttemptsAndLocksAccountConsistently`<br>`failedEmailLoginCountsAttemptsAndLocksAccount`<br>`unknownOrInvalidIdentifiersDoNotThrowOrExposeAccountExistence`<br>`successfulAuthenticationResetsFailedAttemptsAndClearsLock` | Mobile normalization lockout, email lockout, non-enumeration on unknown/malformed inputs, counter & lock reset on success |
| `CustomUserDetailsServiceTest` *(new, 2 tests)* | `resolvesNormalizedMobileNumberAndEnforcesLockState`<br>`invalidOrUnknownMobileDoesNotLeakValidationException` | Normalized Indian mobile resolution, locked-state enforcement, safe `UsernameNotFoundException` |
| `TenantFilterSecurityTest` *(new, 3 tests)* | `unknownAndSuspendedTenantHeadersReturnStructured403AndNeverLeakExceptions`<br>`jwtForSuspendedOrMissingTenantOrDeletedUserReturnsStructured403Or401AndCleansTenantContext`<br>`apiLoginFailuresReturnUniform401WithoutEnumeratingAccountOrLockState` | Structured `403`/`401` JSON & HTML filter error payloads, `TenantContext` cleanup, uniform `401` login failure response |
| `SmartAlertSchedulerTest` *(updated, 3 tests total)* | `nullProfileUsesValidFarmLocationAndSkipsWhenNoValidLocationOrPastForecast` *(new)* + 2 existing alert tests | Fallback from `null`/incomplete `FarmerProfile` to active `Farm` location, skip on blank location, skip on past-dated forecast |
| `WeatherAndMarketSecurityWebTest` *(updated, 3 tests total)* | `authorizedAdminCanTriggerMarketSyncAndFarmerRetainsMarketViewingAccess`<br>`advisorCannotAccessFarmerWeatherOrMarketRoutesAndFarmerCannotTriggerSync`<br>`farmerCanAccessWeatherAndMarketPagesAndValidatesCoordinates` | `ADMIN` `200`/`302` sync on `/api/admin/market-prices/sync` & `/admin/market-prices/sync`, `403` for `FARMER`/`ADVISOR`/anonymous on sync & denied legacy `/farmer/**` sync paths, preserved farmer market read/compare/filters |
| `DevProfileConfigResolutionTest` *(new, 2 tests)* | `devProfileResolvesLocalOverrideFromClasspathWithoutOverridingConfigImport`<br>`directSpringDatasourcePasswordInLocalOverrideFile` | `dev` profile `spring.config.import` loading of `application-local.properties` (`DB_USERNAME`/`DB_PASSWORD`/`ADMIN_BOOTSTRAP_*`/`JWT_SECRET` and direct `spring.datasource.password`) |
| `SecureImageStorageServiceTest` *(new, 1 test)* | `uploadedCropImageRemainsReadableAcrossServiceRestartWhenUploadDirPersists` | Uploaded crop image persistence across simulated service instance restart sharing `UPLOAD_DIR` |

---

## 5. Test Results

### Offline Maven Suite Run (Executed After Final Edit)
- **Command:** `.\mvnw.cmd -o test` (with Java 25 release target)
- **Result:** `Tests run: 136, Failures: 0, Errors: 0, Skipped: 0` — **`BUILD SUCCESS`** (`Total time: 22.687 s`, `47` test classes executed).

### Per-Category Verified Breakdown (Post-Edit Run)
- **Configuration (`1` class, `2` tests):** `DevProfileConfigResolutionTest` (`2`)
- **Controllers (`4` classes, `16` tests):** `AuthViewControllerTest` (`7`), `FarmCropSecurityWebTest` (`3`), `HomeControllerTest` (`3`), `WeatherAndMarketSecurityWebTest` (`3`)
- **Integration Unit Adapters (`6` classes, `16` tests):** `DataGovMarketAdapterTest` (`1`), `DiseaseAiAdaptersTest` (`4`), `ExternalAgronomyLlmAdapterTest` (`1`), `ExternalApiAuthAndErrorHandlingTest` (`7`), `MySchemeIntegrationAdapterTest` (`1`), `WeatherAdaptersTest` (`2`)
- **Multitenancy (`1` class, `4` tests):** `TenantIsolationGuardTest` (`4`)
- **Schedulers (`5` classes, `8` tests):** `CropReminderSchedulerTest` (`2`), `ExternalDataSyncSchedulerTest` (`1`), `SchemeReminderSchedulerTest` (`1`), `SmartAlertSchedulerTest` (`3`), `SubscriptionLifecycleSchedulerTest` (`1`)
- **Security (`10` classes, `32` tests):** `AdminTenantWebSecurityTest` (`2`), `AuthenticationEventListenerTest` (`4`), `CustomUserDetailsServiceTest` (`2`), `DiseaseSecurityWebTest` (`4`), `FarmOperationsSecurityWebTest` (`1`), `Phase9FinanceAndNotificationSecurityWebTest` (`2`), `SchemeSecurityWebTest` (`4`), `SecurityAuthorizationAndTenantIsolationTest` (`8`), `TenantFilterSecurityTest` (`3`), `VoiceAssistantSecurityWebTest` (`2`)
- **Services (`18` classes, `54` tests):** `AdminDashboardServiceImplTest` (`3`), `AdvisorDashboardServiceImplTest` (`4`), `AuthServiceImplTest` (`5`), `CropManagementServiceImplTest` (`2`), `DiseaseIdentificationServiceImplTest` (`6`), `FarmerDashboardServiceImplTest` (`2`), `FarmManagementServiceImplTest` (`2`), `FarmOperationsServiceImplTest` (`3`), `FinancialManagementServiceImplTest` (`3`), `GovernmentSchemeServiceImplTest` (`4`), `MarketPriceIntegrationServiceImplTest` (`1`), `NotificationCenterServiceImplTest` (`1`), `NotificationDispatchServiceImplTest` (`3`), `SchemeEligibilityServiceImplTest` (`4`), `TenantSubscriptionServiceImplTest` (`3`), `VoiceAssistantServiceImplTest` (`3`), `WeatherIntegrationServiceImplTest` (`2`), `VoiceIntentClassifierTest` (`3`)
- **Utilities (`2` classes, `4` tests):** `SecureDocumentStorageServiceTest` (`3`), `SecureImageStorageServiceTest` (`1`)

### Scope Exclusions & Unexecuted Checks
- `LiveExternalApiConnectivityTest` (1 of 48 test source files) is tagged `@Tag("live-api")` and excluded from default runs by `pom.xml` (`<test.excludedGroups>live-api</test.excludedGroups>`); live Data.gov.in, Open-Meteo, and Gemini API calls were **not** executed during Milestone 1.
- Automated `@WebMvcTest` and Mockito suites use mocked services/repositories; no `@SpringBootTest` database integration test suite exists yet. However, a live local `dev` boot smoke test using git-ignored `application-local.properties` connected to MySQL `8.4.9` (`krushi_mitra`), validated all `11` Flyway migrations (`V1`–`V11`), passed Hibernate `ddl-auto=validate`, started Tomcat (`9.679 s`), and returned HTTP `200` (`status: UP`, `db: UP`) on `/actuator/health`.
- Live Render Starter cloud deployment and persistent disk verification (`/app/uploads`) were **not** executed against live Render infrastructure.
- Static secret scan across `src/main` and root files returned `0` matches for the removed plaintext dev DB and bootstrap admin credentials.

---

## 6. Remaining Problems (Tracked for Subsequent Milestones)

Per `KRUSHI_MITRA_COMPLETE_PROJECT_STATUS_AUDIT.md`:
1. **`KM-P0-06` Live Cloud Verification Pending:** Verify persistent `/app/uploads` behavior on live Render Starter deployment with persistent `DOCUMENT_ENCRYPTION_KEY`, `JWT_SECRET`, and single-instance plan limits (`maxInstances: 1`).
2. **Milestone 2 (`KM-P1-01`) — Login Page Redesign & Farmer OTP Removal:** Existing outdated login/registration templates and farmer OTP endpoints remain in place until Milestone 2.
3. **Milestone 3 (`KM-P1-02` to `KM-P1-06`) — Missing Domain Modules & Integrations:** Farmer/Advisor profile management, personalized crop recommendation engine, SMS notification gateway wiring, myScheme official sync adapter, and REST API parity across farmer/advisor modules.
4. **Milestone 4 (`KM-P2-01` to `KM-P2-04`) — Rural Offline PWA, Visualizations & Multi-Language i18n:** Localizing CDN assets, service worker/PWA manifest, Chart.js market/expense charts, `hi`/`te`/`ta` resource bundles, and Admin operational controls.
5. **Milestone 5 (`KM-P1-07`, `KM-P3-01` to `KM-P3-04`) — Production Keys & End-to-End QA:** Configuring live provider keys, adding `@SpringBootTest` + real MySQL/Flyway integration tests, browser E2E verification, OpenAPI 3 documentation, financial PDF export, and public auth rate limiting.

---

## 7. Manual Eclipse Verification Instructions

1. **Configure Local Credentials (Never Commit Secrets):**
   - **Option A (Recommended — Local Git-Ignored Override File):** Copy `application-local.properties.example` to `application-local.properties` in the project root (`C:\Users\sunil\eclipse-workspace\krushi_mitra_app\application-local.properties`) and fill in your local values for:
     - `DB_USERNAME` / `DB_PASSWORD` (and `DB_URL` if non-default)
     - `ADMIN_BOOTSTRAP_EMAIL` / `ADMIN_BOOTSTRAP_PASSWORD`
     - `DOCUMENT_ENCRYPTION_KEY` / `JWT_SECRET`
   - **Option B (Eclipse Run Configuration Environment Variables):** In Eclipse, open **Run -> Run Configurations... -> Java Application -> `KrushiMitraApplication` -> Environment**, and add `DB_USERNAME`, `DB_PASSWORD`, `ADMIN_BOOTSTRAP_EMAIL`, `ADMIN_BOOTSTRAP_PASSWORD`, `DOCUMENT_ENCRYPTION_KEY`, and `JWT_SECRET`.
2. **Run with `dev` Profile in Eclipse:**
   - Ensure active profile is `dev` (VM argument `-Dspring.profiles.active=dev` or Program argument `--spring.profiles.active=dev`).
   - Start `KrushiMitraApplication` and confirm clean MySQL connection and Flyway `V1`–`V11` startup without missing-secret errors.
3. **Verify Mobile Brute-Force Lockout (`KM-P0-01`):**
   - Submit 5 consecutive wrong-password logins via `POST /api/auth/login` or `/auth/login` using an active farmer mobile number (for example, `9876543210` or `+91 9876543210`).
   - Verify HTTP `401 Unauthorized` with `"Invalid credentials."` on REST failures (same message whether nonexistent or locked) and confirm `failed_login_attempts` / `locked_until` updates in MySQL `users` and `LOGIN_FAILED` / `ACCOUNT_LOCKED` rows appear in `audit_logs`.
4. **Verify Tenant Filter Error Responses (`KM-P0-02`):**
   - Send `GET /api/farmer/crops` with header `X-Tenant-Code: INVALID_TENANT` or a suspended tenant code.
   - Verify structured HTTP `403 Forbidden` JSON (`success=false`, `status=403`, `error`, `message`, `path`, `timestamp`) with no Java stack trace returned.
5. **Verify Admin Market Sync Authorization (`KM-P0-04`):**
   - Log in as a Farmer: verify `GET /farmer/market-prices` renders market prices while `POST /api/admin/market-prices/sync` returns HTTP `403`.
   - Log in as an Admin: open `/admin/dashboard#agri-section`, click **Sync Live APMC Prices** (`POST /admin/market-prices/sync`), and verify farmer roles cannot invoke the endpoint.
6. **Verify Smart Alert Scheduler Stability (`KM-P0-03`):**
   - Test scheduled/triggered `SmartAlertScheduler.evaluateFreshWeatherAlerts()` with a farmer account that lacks a `FarmerProfile` row (with or without an active `Farm` district/state) and confirm no `NullPointerException` is thrown in Eclipse console logs.
7. **Verify Local Upload Persistence (`KM-P0-06`):**
   - Keep `DOCUMENT_ENCRYPTION_KEY` constant in `application-local.properties` (or Run Config), upload a crop image or document, restart `KrushiMitraApplication` in Eclipse, and verify the uploaded file remains readable from `UPLOAD_DIR` (`./uploads`).
