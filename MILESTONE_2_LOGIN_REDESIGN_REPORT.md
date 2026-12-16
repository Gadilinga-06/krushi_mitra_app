# Krushi Mitra — Milestone 2: Login Redesign & Farmer OTP Removal Report

**Date:** 2026-12-06  
**Task Scope:** Milestone 2 (`KM-P1-01`) — Cinematic Login Page Redesign, Three-Role Authentication Enforcement, and Complete Removal of Farmer OTP Login & Registration  
**Database Baseline:** Flyway `V1`–`V11` preserved completely untouched (`MySQL 8.4.9`, schema `krushi_mitra`).

---

## 1. Validation Scorecard (Section 13 Checklist)

| # | Validation Criterion | Classification | Evidence / Verification Scope |
| :-: | --- | :---: | --- |
| 1 | Offline Maven test suite (`.\mvnw.cmd -o test`) | **PASS** | `144` tests run, `0` failures, `0` errors, `0` skipped across `49` test classes (`32.639 s`, `BUILD SUCCESS`). |
| 2 | Application startup against local MySQL (`dev` profile) | **PASS** | Live local boot succeeded in `9.885 s`; `/actuator/health` returned HTTP `200` (`db: UP`, `MySQL 8.4.9`). |
| 3 | Flyway migrations `V1`–`V11` unchanged | **PASS** | All 11 SQL files retain `05-12-2026` timestamps; live MySQL boot validated all `11` migrations (`Schema krushi_mitra is up to date`). |
| 4 | Existing user accounts & database rows preserved | **PASS** | Zero DDL modifications; `AdminBootstrapRunner` preserved existing admin user without overwriting or duplicating accounts. |
| 5 | Farmer mobile + password login & cross-role isolation | **PASS** | Unit (`AuthServiceImplTest`) & MockMvc (`AuthViewControllerTest`, `AuthApiControllerTest`) + lockout tests (`AuthenticationEventListenerTest`, `CustomUserDetailsServiceTest`) pass. |
| 6 | Advisor email + password login | **PASS** | Verified in `AuthViewControllerTest` (approved passes; unapproved/unverified blocked; farmer/admin blocked on Advisor portal). |
| 7 | Admin email + password login & no public admin signup | **PASS** | Verified in `AuthViewControllerTest` & live `GET /auth/register/admin -> HTTP 404`; dev admin hint removed from UI. |
| 8 | Registration workflows (Farmer, Advisor, Tenant) | **PASS** | Farmer enforces strong password + `acceptTerms=true` + no OTP; Advisor supports optional mobile + email verification + pending approval; Tenant redirects to `?role=admin`. |
| 9 | Advisor admin-approval workflow preserved | **PASS** | `CustomUserPrincipal` keeps advisor disabled until `emailVerified && approvalStatus == APPROVED` (`AuthServiceImplTest`); `AdvisorManagementServiceImplTest` (`5` tests) and `AdminTenantWebSecurityTest` verify both default verification enforcement and Admin-confirmed `Verify & Approve`. |
| 10 | Spring Security protections (BCrypt, CSRF, logout, lockout, tenant isolation) | **PASS** | Verified across `AuthViewControllerTest`, `TenantFilterSecurityTest`, `SecurityAuthorizationAndTenantIsolationTest`, `AuthenticationEventListenerTest`. |
| 11 | Obsolete Farmer OTP endpoints disabled | **PASS** | Live server returned `HTTP 404` for `POST /api/auth/farmer/send-otp` & `/api/auth/farmer/verify-otp`; MockMvc returned `404` on both MVC & API OTP routes; zero OTP references left in `src/main`. |
| 12 | Login page desktop/mobile markup & visual browser layout | **PASS** (Markup/CSS/MockMvc)<br>**NOT VERIFIED** (Headless browser viewport) | HTML/CSS/JS verified (`3` role cards, no 4th tab, no OTP UI, single-column `< 576px` CSS, `200 OK` on `/auth/login`, `/css/app.css`, `/js/login-motion.js`). Visual headless Chromium viewport screenshot check was not executed yet (`KM-P3-02`). |
| 13 | Background `<video>`, poster fallback & reduced-motion behavior | **PASS** (Markup/JS/CSS fallback)<br>**NOT VERIFIED** (Real `.mp4` playback) | `<video id="kmBgVideo">` (`autoplay muted loop playsinline`), `km-video-poster`, `prefers-reduced-motion`, and JS `error` fallback verified in markup/MockMvc; live `.mp4` stream playback unverified because no licensed `.mp4` file is bundled yet (`/videos/README.txt` added). |
| 14 | Zero secrets committed in tracked files | **PASS** | Tracked secret scan returned `0` matches; `application-local.properties` remains git-ignored. |
| 15 | Milestone 1 security fixes preserved intact | **PASS** | All Milestone 1 tests (`AuthenticationEventListenerTest`, `CustomUserDetailsServiceTest`, `TenantFilterSecurityTest`, `SmartAlertSchedulerTest`, `WeatherAndMarketSecurityWebTest`, `SecureImageStorageServiceTest`, `DevProfileConfigResolutionTest`) passed in the post-Milestone-2 run. |

---

## 2. Files Created, Modified, and Removed

### Files Created
- `src/main/java/com/krushimitra/security/LoginPortalPolicy.java` — Shared portal role & identifier-channel validation (`FARMER` mobile-only + `ROLE_FARMER`, `ADVISOR` email + `ROLE_ADVISOR`, `ADMIN` email + `ROLE_ADMIN`, non-escalation guarantees).
- `src/main/resources/static/videos/README.txt` — Guide specifying `src/main/resources/static/videos/farm-background.mp4` placement and fallback behavior.
- `src/test/java/com/krushimitra/controller/AuthApiControllerTest.java` — REST WebMvc test suite covering `/api/auth/**` OTP `404` removal, validation, registration copy, and portal login behavior.
- `src/test/java/com/krushimitra/service/impl/AdvisorManagementServiceImplTest.java` — Unit tests covering strict unverified-email rejection, Admin-confirmed `Verify & Approve` (`confirmUnverifiedEmail=true`), `PENDING_VERIFICATION -> ACTIVE` transition, audit logging, cross-tenant rejection, and rejection flow.
- `MILESTONE_2_LOGIN_REDESIGN_REPORT.md` — This validation report.

### Files Modified
- **Security & Filters:**
  - `src/main/java/com/krushimitra/security/SecurityConfig.java` — Permits `/videos/**`, wires `PortalLoginDetails` (`AuthenticationDetailsSource`), `PortalAwareDaoAuthenticationProvider` (`@Bean`), and safe `failureHandler` preserving `?role=farmer|advisor|admin&error=true`.
  - `src/main/java/com/krushimitra/security/TenantContextFilter.java` — Skips tenant DB lookup for static `/videos/**` assets.
- **Auth Services, Controllers & DTOs:**
  - `src/main/java/com/krushimitra/dto/FarmerRegisterRequest.java` — Requires `@NotBlank` + 8–72 char strong password policy (`uppercase`, `lowercase`, `digit`, `special`) + confirmation + `@AssertTrue acceptTerms`.
  - `src/main/java/com/krushimitra/dto/AdvisorRegisterRequest.java` — Added optional validated `mobileNumber`.
  - `src/main/java/com/krushimitra/dto/AuthLoginRequest.java` — Added optional `loginRole` field for REST portal verification.
  - `src/main/java/com/krushimitra/service/AuthService.java` — Removed `sendFarmerOtp` and `verifyFarmerOtp`.
  - `src/main/java/com/krushimitra/service/impl/AuthServiceImpl.java` — Removed OTP flows, `OtpVerificationRepository`, and `SmsGateway` auth dependency; added strict password/terms validation on farmer registration, optional normalized mobile storage & uniqueness check on advisor registration, optional `loginRole` check on API login, and `try/finally` `TenantContext` restoration.
  - `src/main/java/com/krushimitra/controller/AuthViewController.java` — Removed `/auth/farmer/send-otp` & `/auth/farmer/verify-otp` routes, removed OTP model attributes, clamped `?role=` safely to `farmer|advisor|admin`, updated redirects, and clarified advisor registration flash copy to note `[DEV-ONLY EMAIL]` console output when SMTP is unconfigured.
  - `src/main/java/com/krushimitra/controller/AuthApiController.java` — Removed `/api/auth/farmer/send-otp` & `/api/auth/farmer/verify-otp`; fixed `/api/auth/farmer/register` message to `"Farmer registered successfully."`.
  - `src/main/java/com/krushimitra/config/ExternalIntegrationConfigValidator.java` — Renamed diagnostic label from `"SMS OTP Gateway"` to `"SMS Gateway"`.
- **Advisor Approval & Verification Workflow (Post-M2 Fix):**
  - `src/main/java/com/krushimitra/service/AdvisorManagementService.java` & `src/main/java/com/krushimitra/service/impl/AdvisorManagementServiceImpl.java` — Added `approveAdvisor(Long advisorProfileId, Long adminUserId, boolean confirmUnverifiedEmail)` with strict default rejection when `!emailVerified`, while allowing explicit Admin `Verify & Approve` (`confirmUnverifiedEmail=true`) to verify email, activate `PENDING_VERIFICATION` users, log `ADVISOR_EMAIL_VERIFIED_BY_ADMIN` + `ADVISOR_APPROVED`, and approve the profile.
  - `src/main/java/com/krushimitra/controller/AdminDashboardController.java` & `src/main/java/com/krushimitra/controller/AdminApiController.java` — Wired `@RequestParam(defaultValue = "false") boolean confirmUnverifiedEmail` on `POST /admin/advisors/{profileId}/approve` and `POST /api/admin/advisors/{profileId}/approve`, and added MVC flash error handling for validation/not-found errors.
- **UI Templates, Styles, Scripts & i18n:**
  - `src/main/resources/templates/auth/login.html` — Complete cinematic redesign with local `<video>` backdrop + `/images/login-farm-sunrise.jpg` poster fallback, brand messaging, Kannada/English toggle, exactly 3 accessible role cards, 3 isolated role forms, zero OTP UI, zero 4th role tab, zero dev admin hints, and no background playback button (`#toggleMotionBtn` removed per user request).
  - `src/main/resources/templates/dashboard/admin-dashboard.html` — Replaced dead `th:disabled="${!adv.emailVerified}"` Approve button in `#advisors-section` with active **`Approve`** (when verified) and **`Verify & Approve`** (`confirmUnverifiedEmail=true` + `data-confirm` prompt when `!adv.emailVerified`).
  - `src/main/resources/static/css/app.css` — Replaced canvas/4-col styling with video/poster layer styles, accessible focus rings, touch targets (`min-height: 48px`/`76px`), 3-column responsive grid, and `@media (prefers-reduced-motion: reduce)`.
  - `src/main/resources/static/js/login-motion.js` — Replaced synthetic canvas animation with `<video>` playback controller (without manual play/pause toggle button), `error` poster fallback, `prefers-reduced-motion` pause/listener, keyboard-navigable `tablist` role switcher, `.km-toggle-password` handlers, and submit loading spinner.
  - `src/main/resources/templates/auth/register-farmer.html` — Required strong password + show/hide toggle, Terms & Privacy acceptance checkbox, no OTP copy.
  - `src/main/resources/templates/auth/register-advisor.html` — Added optional Mobile Number input; updated sign-in link to `?role=advisor`.
  - `src/main/resources/templates/auth/register-tenant.html` — Aligned video/poster stage cleanly and updated sign-in link to `?role=admin`.
  - `src/main/resources/templates/auth/forgot-password.html` — Documented mobile-only farmer password recovery limitation alongside email reset form.
  - `src/main/resources/templates/auth/verify-email-result.html` — Updated sign-in link (`?role=advisor`).
  - `src/main/resources/templates/index.html` — Updated login CTA text.
  - `src/main/resources/templates/farmer/notification-preferences.html` — Removed stale `"OTP SMS only"` wording while preserving SMS preference persistence.
  - `src/main/resources/messages.properties` & `src/main/resources/messages_kn.properties` — Added English and Kannada login branding & 3-role strings.
- **Documentation & Tests:**
  - `README.md` & `API_REFERENCE.md` — Removed obsolete Farmer OTP docs and documented password/portal auth, strong validation, recovery limitations, removed OTP routes, and local background video asset placement.
  - `src/test/java/com/krushimitra/controller/AuthViewControllerTest.java` — Expanded comprehensive tests for UI video/poster/3-role cards, OTP removal, strong registration validation, cross-role portal rejection, advisor approval gating, admin public signup blocking, CSRF cookie round-trip, and session invalidation logout.
  - `src/test/java/com/krushimitra/service/impl/AuthServiceImplTest.java` — Replaced obsolete OTP unit tests with farmer strong-password/terms/mobile tests, advisor mobile uniqueness/approval gate tests, portal role login checks, and one-time reset token reuse test.
  - `src/test/java/com/krushimitra/controller/HomeControllerTest.java` — Added public asset/CSS/JS media assertions (`/videos/README.txt`, `prefers-reduced-motion`, 3-column grid, poster fallback).
  - `src/test/java/com/krushimitra/security/AdminTenantWebSecurityTest.java` — Added Admin advisor approval WebMvc tests verifying `#advisors-section` renders an enabled **`Verify & Approve`** button when `emailVerified=false`, MVC/API approval with `confirmUnverifiedEmail=true`, CSRF enforcement, and `ROLE_FARMER` `403` isolation.

### Files Removed
- `src/main/java/com/krushimitra/dto/OtpSendRequest.java`
- `src/main/java/com/krushimitra/dto/OtpVerifyRequest.java`

---

## 3. Authentication & Security Changes Detail

1. **Farmer Authentication:**
   - **Login:** Registered 10-digit Indian mobile number (`name="email"`, `type="tel"`, `inputmode="numeric"`) + Password + hidden `loginRole=FARMER`. Normalized via `PhoneNumberUtils.normalizeMobileOrRaw` in `CustomUserDetailsService` and counted consistently on failures in `AuthenticationEventListener`. `PortalAwareDaoAuthenticationProvider` & `LoginPortalPolicy` prevent emails, Advisors, or Admins from authenticating via the Farmer form (`InsufficientAuthenticationException` -> redirects safely to `/auth/login?role=farmer&error=true` with no session created).
   - **Registration (`/auth/register/farmer`, `/api/auth/farmer/register`):** Enforces valid Indian mobile number, uniqueness (`existsByMobileNumber`), 8–72 character strong password + confirmation, and `acceptTerms=true` with zero SMS/OTP calls. `mobile_verified` remains `false` transparently rather than fabricating verification.
2. **Advisor Authentication:**
   - **Login:** Registered email + Password + `loginRole=ADVISOR`; rejects non-email identifiers, `FARMER`/`ADMIN` accounts, unverified emails (`!user.isEmailVerified()`), and unapproved profiles (`ApprovalStatus != APPROVED`).
   - **Registration (`/auth/register/advisor`, `/api/auth/advisor/register`):** Supports optional normalized Indian mobile number (`existsByMobileNumber` uniqueness check), keeps `UserStatus.PENDING_VERIFICATION` + `ApprovalStatus.PENDING` + email verification link untouched.
3. **Admin Authentication:**
   - **Login:** Administrator email + Password + `loginRole=ADMIN`; rejects non-email inputs and `FARMER`/`ADVISOR` accounts; includes optional collapsible FPO Tenant Code for onboarded tenant admins (auto-opened after `/auth/register/tenant`).
   - **Governance & Anti-Escalation:** Browser-supplied `loginRole` never grants roles—authorities still come exclusively from DB-backed `CustomUserDetailsService`, and any unknown/tampered `loginRole` fails authentication cleanly. Public admin registration routes remain nonexistent (`404`), and hardcoded dev admin email hints were removed from `login.html`.
4. **Farmer OTP Removal:**
   - Removed `/auth/farmer/send-otp`, `/auth/farmer/verify-otp`, `/api/auth/farmer/send-otp`, `/api/auth/farmer/verify-otp`, `#optionalOtpDrawer`, `OtpSendRequest`, `OtpVerifyRequest`, `AuthService.sendFarmerOtp`, and `AuthService.verifyFarmerOtp`, and fixed `/api/auth/farmer/register` message `"Farmer registered and OTP sent."` -> `"Farmer registered successfully."`.
   - Kept `SmsGateway` / `HttpSmsGateway` and `V1` table `otp_verifications` untouched so notification/SMS infrastructure and Flyway `V1`–`V11` remain intact.

---

## 4. Test & Live MySQL Verification Results

### Automated Test Suite (`.\mvnw.cmd -o test`, Post-Final Code Edit)
- **Result:** **`Tests run: 144, Failures: 0, Errors: 0, Skipped: 0`** (`BUILD SUCCESS`, `32.639 s`, `49` test classes executed).
- Key updated/new suites:
  - `AuthViewControllerTest` (`7` tests): UI 3-role cards/video/poster/Kannada i18n, strong farmer registration validation, Farmer mobile login & cross-role isolation, Advisor approval & verification enforcement, Admin role enforcement & `404` signup block, removed OTP `404` + session-invalidating logout, tenant redirect & CSRF recovery.
  - `AuthApiControllerTest` (`3` tests): `/api/auth/farmer/send-otp` & `verify-otp` & `/api/auth/admin/register` -> `404`, `/api/auth/farmer/register` clean `201` message + `400` field validations, `/api/auth/login` JWT + uniform `401` on bad credentials/role mismatch.
  - `AuthServiceImplTest` (`4` tests): Farmer terms/strong-password/duplicate-mobile validation, Advisor optional mobile & email/approval gates, portal role enforcement on API login, password reset unlock & one-time token reuse prevention.
  - `AdvisorManagementServiceImplTest` (`5` tests): Strict default unverified-email rejection, Admin `Verify & Approve` (`confirmUnverifiedEmail=true`) email verification + `ACTIVE` transition + audit logs + notification email, cross-tenant rejection, and rejection workflow.
  - `AdminTenantWebSecurityTest` (`3` tests): Admin-only SaaS plan API access, CSRF/role protection, `#advisors-section` active `Verify & Approve` rendering, and MVC/API `confirmUnverifiedEmail=true` advisor approval.
  - `HomeControllerTest` (`3` tests): Public access + reduced-motion/poster/3-role CSS & JS assertions + `/videos/README.txt`.
- **Exclusions:** `LiveExternalApiConnectivityTest` (`1` of `50` test files, `@Tag("live-api")`) excluded by `pom.xml`.

### Live MySQL Server & HTTP Probe (`task-989`, Port `18086`, Profile `dev`, Earlier M2 Run)
- **MySQL & Flyway:** Connected to MySQL `8.4.9` (`krushi_mitra`), validated all `11` Flyway migrations (`V1`–`V11`), initialized Hibernate `EntityManagerFactory` (`ddl-auto=validate`), registered `portalAuthenticationProvider`, preserved existing `ROLE_ADMIN` account (`AdminBootstrapRunner`), and booted Tomcat in `9.885 s`.
- **Live HTTP Results Verified:**
  - `GET /actuator/health` -> `HTTP 200` (`status: UP`, `db: UP`)
  - `GET /api/health` -> `HTTP 200`
  - `GET /auth/login` -> `HTTP 200` (`HAS_VIDEO=True`, `HAS_POSTER=True`, `HAS_THREE_TABS=True`, `HAS_OTP=False`, `HAS_4TH_TAB=False`)
  - `GET /auth/register/farmer`, `/auth/register/advisor`, `/auth/forgot-password` -> `HTTP 200`
  - `GET /css/app.css`, `/js/login-motion.js`, `/images/login-farm-sunrise.jpg`, `/videos/README.txt` -> `HTTP 200`
  - `GET /auth/register/admin` -> `HTTP 404`
  - `POST /api/auth/farmer/send-otp` -> `HTTP 404`
  - `POST /api/auth/farmer/verify-otp` -> `HTTP 404`
  - `POST /api/auth/login` (unknown account) -> `HTTP 401`

---

## 5. Known Limitations & Remaining Issues

### Known Limitations Introduced / Documented in Milestone 2
1. **Local Background Video File Placement Required:** No copyrighted video asset was downloaded. Placing a licensed `.mp4` clip at `src/main/resources/static/videos/farm-background.mp4` activates `<video>` playback automatically; until then, `/images/login-farm-sunrise.jpg` renders seamlessly as the fallback poster.
2. **Mobile-Only Farmer Password Recovery:** Without OTP or email, farmers who omit an optional email address during registration cannot use email-token self-service recovery (`/auth/forgot-password`) and must request a reset through their Tenant/Platform Administrator.
3. **`mobile_verified` Flag:** Newly registered farmers now start active with mobile+password authentication (`mobile_verified=false`) rather than faking SMS verification.
4. **Dev Key Configuration:** Local [application-local.properties](file:///C:/Users/sunil/eclipse-workspace/krushi_mitra_app/application-local.properties) still leaves `JWT_SECRET` and `DOCUMENT_ENCRYPTION_KEY` commented out, causing dev startups to use ephemeral keys across restarts until set.

### Remaining Issues for Subsequent Milestones (`M3`–`M5`)
Per `KRUSHI_MITRA_COMPLETE_PROJECT_STATUS_AUDIT.md`:
- **Milestone 3 (`KM-P1-02` to `KM-P1-06`):** Dedicated Farmer/Advisor Profile pages & APIs, Personalized Crop Recommendation Engine, general SMS alert dispatch wiring in `NotificationDispatchServiceImpl`, `MySchemeIntegrationAdapter` sync wiring, and Advisor/Admin REST API parity.
- **Milestone 4 (`KM-P2-01` to `KM-P2-04`):** Localizing Bootstrap/Chart.js static assets, repairing `sw.js` & PWA `manifest.webmanifest` icons for offline use, historical charts, 5-language (`hi`/`te`/`ta`/`kn`/`en`) bundles, and Admin operational controls.
- **Milestone 5 (`KM-P0-06` live verification, `KM-P1-07`, `KM-P3-01` to `KM-P3-04`):** Live external API keys, `@SpringBootTest`/Flyway real-DB integration tests, Playwright browser E2E visual/responsive verification, `springdoc-openapi`, Financial PDF export, auth rate limiting, and Render Starter live `/app/uploads` persistence verification.
