# KRUSHI MITRA — COMPLETE PROJECT STATUS AUDIT & REMAINING DEVELOPMENT ROADMAP

**Audit Date:** 2026-12-06  
**Repository Audited:** `C:\Users\sunil\eclipse-workspace\krushi_mitra_app`  
**Audit Mode:** Strict Read-Only Evidence-Based Audit (zero source/config/database/Flyway modifications performed)  
**Target Baseline:** Java 25, Spring Boot 4.2.0, Spring MVC/Security/Data JPA, Thymeleaf + Bootstrap 5, MySQL 8+, Flyway V1–V11

---

## Status Classification & Priority Taxonomy

- **Feature Statuses**
  - `COMPLETED` — Implemented end-to-end (UI/API, controller, service, repository, schema), wired into the application, and backed by passing unit/MockMvc checks with no blocking defects.
  - `PARTIALLY COMPLETED` — Core implementation works, but required sub-features, wiring, configuration, UI/API parity, or live integrations are incomplete or disabled.
  - `IMPLEMENTED BUT NOT WORKING` — Code exists, yet runtime defects, URL security conflicts, or self-defeating logic prevent the feature from functioning as designed.
  - `MISSING` — No implementation exists in the codebase against Master Development Requirements or requested scope.
  - `NOT VERIFIED` — Cannot be confirmed at runtime in this audit (for example, external provider endpoints lacking API keys or live MySQL state outside the sandbox).
  - `PRODUCTION GAP` — Implemented for local development, but missing hardening, persistence, secrets hygiene, or operational safeguards required for production deployment.
- **Verification Dimensions Distinguished:** Implemented | Unit/MockMvc Tested | Live Functionally Verified | Production-Ready
- **Priorities:** `P0` (Critical Bugs / Security Blockers) | `P1` (Core Missing / Broken Functional Flows) | `P2` (UI/UX, Offline PWA, Charts, Localization) | `P3` (Production Ops, Integration Tests, API Docs, Polish)

---

## Section A: Executive Summary

Krushi Mitra is a substantial, multi-tenant AgriTech SaaS codebase with **313 Java source files** in `src/main/java`, **43 Java test files** in `src/test/java`, **33 Thymeleaf HTML templates**, **7 static assets**, and **11 versioned Flyway migrations (`V1`–`V11`)** defining **37 database tables**. Core backend domain workflows—multi-tenancy, SaaS quotas, farms/fields, crop cycles, farm operations (labour/inventory/equipment), finance ledger, disease identification queue, scheme eligibility matching, in-app notifications, and rule-based voice assistant—are cleanly architected with zero compilation issues, and **122 offline tests across 42 test classes pass** (`0` failures, `0` errors, `0` skipped).

However, the audit identified **critical gaps between codebase existence and full production completion**:

1. **Active Runtime & Security Bugs (`P0`):**
   - **Farmer Brute-Force Lockout Bypass:** `AuthenticationEventListener.onAuthenticationFailure` looks up failed logins only by `email`, never by normalized `mobileNumber` (`PhoneNumberUtils`), leaving farmer mobile+password logins without failed-attempt increments or account locking.
   - **Unhandled Exceptions in Security/Tenant Filters:** `TenantContextFilter` and `JwtAuthenticationFilter` invoke `TenantResolverService` outside MVC exception handling (`@ControllerAdvice`), causing invalid tenant codes or suspended-tenant JWTs to throw unhandled exceptions (`500`) instead of structured `401`/`403` responses.
   - **Weather Smart Alert `NullPointerException`:** `SmartAlertScheduler.evaluateFreshWeatherAlerts()` falls back to `Farm` state/district when `FarmerProfile` is `null` or incomplete, but still dereferences `prof.getDistrict()` and `prof.getState()` at lines 216, 238, and 240.
   - **Admin Market Sync Blocked (`403`):** `MarketPriceController.triggerAdminSync` (`/farmer/market-prices/sync`) and `MarketPriceApiController.sync` (`/api/farmer/market-prices/sync`) require `@PreAuthorize("hasRole('ADMIN')")` under `/farmer/**` and `/api/farmer/**`, which `SecurityConfig` restricts solely to `ROLE_FARMER`.
   - **Secrets in Tracked Files:** Local development database and bootstrap administrator credentials are stored in plaintext inside `src/main/resources/application-dev.properties` and documented in `README.md`.
2. **Requested & Master Scope Gaps:**
   - **Login Redesign Pending:** `login.html`, `AuthViewController`, `AuthApiController`, and `AuthServiceImpl` still retain the optional Farmer OTP login drawer/endpoints (`send-otp`/`verify-otp`), 4 role tabs instead of 3 role cards, and CSS Ken Burns/canvas animation instead of an HTML5 background `<video>`.
   - **Broken PWA / Offline Support:** `sw.js` actively deletes all caches and unregisters itself (`self.registration.unregister()`), `manifest.webmanifest` lacks icon entries, only 2 of 33 templates reference the manifest, and all 33 templates load Bootstrap CSS/Icons exclusively from `cdn.jsdelivr.net`.
   - **Disconnected Integrations & Unconfigured Keys:** `MySchemeIntegrationAdapter` has 0 callers; `SmsGateway` is wired only to OTP (ignored by `NotificationDispatchServiceImpl` despite `smsEnabled` preference); external provider API keys (`DATA_GOV_API_KEY`, `DISEASE_*`, `MYSCHEME_*`, `ASSISTANT_LLM_KEY`, `WEATHER_IMD_*`, `SMS_*`, `MAIL_*`, `JWT_SECRET`, `DOCUMENT_ENCRYPTION_KEY`) are all unset in the OS environment. Only unauthenticated **Open-Meteo** live connectivity was verified (`200 OK`).
   - **Missing Functional Features:** Dedicated Farmer/Advisor profile management UI/APIs, personalized crop recommendation engine, historical market/weather trend charts, interactive Chart.js finance/analytics charts, PDF report export, Hindi/Telugu/Tamil UI resource bundles, and Swagger/OpenAPI 3 documentation.
   - **Production Persistence & Test Coverage Gaps:** `render.yaml` lacks a persistent disk mount for `/app/uploads` (losing uploaded leaf images, financial receipts, and encrypted scheme documents across container restarts); automated tests include `0` `@SpringBootTest` full-context tests, `0` `@DataJpaTest`/Flyway-MySQL tests, and `0` frontend E2E tests.

| Audit Metric (Across 20 Audited Functional Areas) | Count | Share |
| --- | ---: | ---: |
| `COMPLETED` | 5 | 25.0% |
| `PARTIALLY COMPLETED` | 10 | 50.0% |
| `IMPLEMENTED BUT NOT WORKING` | 2 | 10.0% |
| `MISSING` | 3 | 15.0% |
| **Total Audited Areas** | **20** | **100.0%** |

---

## Section B: Technology Stack Status

| Layer / Technology | Master Requirement | Observed Version / Implementation (`pom.xml` & Repo) | Status | Verification Evidence |
| --- | --- | --- | --- | --- |
| **Java Runtime** | Java 25 | `<java.version>25</java.version>` in `pom.xml:19`; built/tested on JDK `27.0.1.1` (`--release 25`); Docker `eclipse-temurin:25-jdk` / `25-jre` | `COMPLETED` | `pom.xml:19-22,178`; `Dockerfile:4,14`; Maven test run |
| **Spring Boot** | Current stable Boot supporting Java 25 | `spring-boot-starter-parent` `4.2.0` (Spring Framework `7.1.0`) | `COMPLETED` | `pom.xml:5-9`; Maven test startup log |
| **Spring Web MVC / REST** | Spring MVC & REST APIs | `spring-boot-starter-webmvc` + `spring-boot-starter-restclient` (`RestClient`) | `COMPLETED` | `pom.xml:30-37`; 29 controllers |
| **Spring Security & JWT** | Role-based auth + JWT | `spring-boot-starter-security`, `thymeleaf-extras-springsecurity6`, `io.jsonwebtoken:jjwt-*` `0.13.0` | `PARTIALLY COMPLETED` | `SecurityConfig.java:59-190`; `pom.xml:44-76` (mobile lockout & route-role bugs found) |
| **Spring Data JPA / Hibernate** | JPA / Hibernate ORM | `spring-boot-starter-data-jpa`, `spring.jpa.hibernate.ddl-auto=validate`, `open-in-view=false`, `timezone=Asia/Kolkata` | `COMPLETED` | `pom.xml:79-82`; `application.properties:19-22`; 36 repositories |
| **Validation** | Spring Validation | `spring-boot-starter-validation` (`@Valid` on DTOs/controllers) | `COMPLETED` | `pom.xml:54-57` |
| **Spring Mail** | Spring Mail | `spring-boot-starter-mail` + `SmtpEmailGateway` (dev console fallback when `MAIL_USERNAME` empty; health disabled by default) | `PARTIALLY COMPLETED` | `pom.xml:98-101`; `application.properties:40-46,50`; `SmtpEmailGateway.java` |
| **Spring Scheduler** | Spring Scheduler | `@EnableScheduling` + 5 scheduler components in `com.krushimitra.scheduler` | `PARTIALLY COMPLETED` | `KrushiMitraApplication.java:10`; `SmartAlertScheduler.java:216` NPE bug |
| **Spring Actuator** | Spring Actuator | `spring-boot-starter-actuator` exposing `health,info` | `COMPLETED` | `pom.xml:102-105`; `application.properties:48-50` |
| **MySQL & Flyway** | MySQL + Flyway migrations | `mysql-connector-j`, `spring-boot-starter-flyway`, `flyway-mysql`, `V1`–`V11` SQL scripts | `COMPLETED` | `pom.xml:83-95`; `src/main/resources/db/migration` (`11` files, `37` tables) |
| **Frontend UI** | Thymeleaf, HTML5, CSS3, JS, Bootstrap 5, Responsive UI | 33 Thymeleaf templates, `app.css`, `dashboard.js`, `login-motion.js`, `voice-assistant.js`, Bootstrap `5.3.3` via CDN | `PARTIALLY COMPLETED` | Works online; external CDN breaks offline mode; no Chart.js; login redesign incomplete |
| **PWA & Offline Support** | PWA installable + offline support | `manifest.webmanifest` (no `icons`), `sw.js` (self-unregistering cleanup script), minimal `offline` nav in JS | `IMPLEMENTED BUT NOT WORKING` | `static/sw.js:1-12`; `static/manifest.webmanifest:1-11` |
| **API Docs / PDF / WebSockets** | Swagger/OpenAPI (typical SaaS expectation) & PDF export | Not present in `pom.xml` (`springdoc-openapi`, OpenPDF/iText, WebSocket absent) | `MISSING` | `pom.xml:28-166`; manual `API_REFERENCE.md` only |

---

## Section C: Package Architecture Status

All 15 architectural subpackages exist cleanly under `com.krushimitra` (`313` total `.java` files in `src/main/java`):

| Package | File Count | Role & Notable Contents | Alignment / Findings |
| --- | ---: | --- | --- |
| `com.krushimitra` | 1 | `KrushiMitraApplication` (`@SpringBootApplication`, `@EnableScheduling`, `@EnableConfigurationProperties`) | `COMPLETED` |
| `config` | 5 | `AppProperties`, `WebMvcConfig`, `JpaAuditingConfig`, `AdminBootstrapRunner`, `ExternalIntegrationConfigValidator` | `COMPLETED` (non-blocking config validator logs clear diagnostics) |
| `constants` | 16 | Enums & constants (`RoleName`, `TenantStatus`, `UserStatus`, `SubscriptionStatus`, `ApprovalStatus`, `AssistantLanguage`, `EligibilityStatus`, `ExpenseCategory`, `IncomeCategory`, `NotificationCategory`, `NotificationPriority`, `OtpPurpose`, `SchemeApplicationStatus`, `TokenType`, `VoiceIntent`, `AppConstants`) | `COMPLETED` |
| `controller` | 29 | 14 MVC `@Controller`, 14 `@RestController`, `HomeController` (both) | `PARTIALLY COMPLETED` (`MarketPrice*Controller` `/sync` blocked by `SecurityConfig`; `AdvisorApiController` & `AdminApiController` lack full MVC parity) |
| `dto` | 95 | 94 record/class DTOs & validation-annotated request models + `package-info.java` | `COMPLETED` |
| `entity` | 38 | `BaseEntity`, `TenantAwareEntity`, and 36 `@Entity` classes | `COMPLETED` (`TenantAwareEntity` enforces `tenant_id` in `@PrePersist`/`@PreUpdate`) |
| `exception` | 7 | `GlobalExceptionHandler`, `ExternalApiException`, `ApiErrorResponse`, 4 domain exceptions | `PARTIALLY COMPLETED` (MVC servlet filters throw exceptions bypassing `@ControllerAdvice`) |
| `integration` | 17 | `ResilientHttpClientHelper`, `ExternalCredentialSanitizer`, Weather (`OpenMeteo`, `Imd`), Market (`DataGov`), Disease (`PlantId`, `HuggingFace`), Schemes (`MyScheme`), LLM (`ExternalAgronomyLlm`), `HttpSmsGateway`, `SmtpEmailGateway`, interfaces | `PARTIALLY COMPLETED` (`MySchemeIntegrationAdapter` has `0` callers; external auth fixed via `ResilientHttpClientHelper`) |
| `mapper` | 3 | `UserMapper`, `AdvisorMapper`, `package-info.java` | `COMPLETED` |
| `multitenancy` | 3 | `TenantContext`, `TenantIsolationGuard`, `TenantResolverService` | `COMPLETED` |
| `repository` | 37 | 36 Spring Data JPA interfaces + `package-info.java` | `COMPLETED` (tenant-scoped queries on tenant-owned entities; lacks `@DataJpaTest` runtime tests) |
| `scheduler` | 6 | `ExternalDataSyncScheduler`, `CropReminderScheduler`, `SchemeReminderScheduler`, `SmartAlertScheduler`, `SubscriptionLifecycleScheduler` | `PARTIALLY COMPLETED` (`SmartAlertScheduler` has NPE when `FarmerProfile` is `null`) |
| `security` | 9 | `SecurityConfig`, `JwtTokenProvider`, `JwtAuthenticationFilter`, `TenantContextFilter`, `AuthenticatedTenantSyncFilter`, `CustomUserDetailsService`, `CustomUserPrincipal`, `AuthenticationEventListener`, `RoleBasedAuthSuccessHandler` | `PARTIALLY COMPLETED` (filter exception gap, farmer mobile lockout bypass, `/farmer/**` vs `/sync`, `camera=()`) |
| `service` | 21 | 19 interfaces, `VoiceIntentClassifier`, `package-info.java` | `COMPLETED` |
| `service.impl` | 20 | 19 `@Service` implementations + `package-info.java` | `PARTIALLY COMPLETED` (missing profile, crop recommendation services; `NotificationDispatchServiceImpl` skips SMS) |
| `utils` | 6 | `DateTimeUtils`, `IndianDistrictGeoRegistry`, `PhoneNumberUtils`, `TokenHashUtils`, `SecureImageStorageService`, `SecureDocumentStorageService` | `COMPLETED` |

---

## Section D: Complete Feature Checklist (End-to-End Verification)

| # | Feature / Module | Frontend | Controller / API | Service / Integration | Repository / DB / Flyway | Implemented | Unit/MockMvc Tested | Live Verified | Production-Ready | Status | Concrete Evidence & Gaps |
| :-: | --- | --- | --- | --- | --- | :---: | :---: | :---: | :---: | --- | --- |
| 1 | **Multi-Tenant Isolation & Onboarding** | `register-tenant.html`, `admin/tenants.html` | `AuthViewController`, `AuthApiController`, `AdminDashboardController`, `AdminApiController` | `TenantResolverService`, `TenantIsolationGuard`, `TenantSubscriptionServiceImpl` | `tenants` (V1, V2), `TenantRepository` | Yes | Yes | Partial (startup) | Partial | `COMPLETED` | Cross-tenant isolation tested in `TenantIsolationGuardTest` & `AdminTenantWebSecurityTest`; filter error handling needs hardening (`TenantContextFilter`). |
| 2 | **SaaS Plans, Quotas & Billing Lifecycle** | `admin/tenants.html` | `AdminDashboardController`, `AdminApiController` | `TenantSubscriptionServiceImpl`, `SubscriptionLifecycleScheduler` | `subscription_plans`, `subscriptions` (V1, V2, V10) | Yes | Yes | No | Partial | `COMPLETED` | Quotas enforced (`maxFarmers`, `maxAdvisors`, `maxFarmsPerFarmer`, `maxAiScansPerMonth`, `voiceAssistantEnabled`); automated renewal/expiry tested in `TenantSubscriptionServiceImplTest`. |
| 3 | **Auth, Registration, Lockout & Password Reset** | `login.html`, `register-*.html`, `forgot/reset-password.html` | `AuthViewController`, `AuthApiController` | `AuthServiceImpl`, `CustomUserDetailsService`, `JwtTokenProvider` | `users`, `roles`, `user_roles`, `verification_tokens`, `otp_verifications` | Yes | Yes | No | No | `PARTIALLY COMPLETED` | `AuthenticationEventListener.java:40-48` ignores `mobileNumber` on failures (lockout bypass); `AuthApiController.java:63` still says `"OTP sent"`; Login Redesign & OTP removal (Request #3) not implemented. |
| 4 | **Farmer & Advisor Profile Management** | Eligibility subset only (`schemes.html`); Availability toggle (`advisor-dashboard.html`) | Only `/farmer/schemes/profile` & `/advisor/availability` | Partial in `GovernmentSchemeServiceImpl` & `AdvisorDashboardServiceImpl` | `farmer_profiles` (V1, V8), `advisor_profiles` (V1, V4) | Partial | Partial | No | No | `MISSING` | No `/farmer/profile` or `/advisor/profile` pages/APIs to edit taluk, pincode, experience, soil type, qualification, specialization, or change password; KYC fields (`kyc_verified`) unused. |
| 5 | **Landing Page & Role Dashboards (Farmer / Advisor / Admin)** | `index.html`, `dashboard/*-dashboard.html` | `HomeController`, `FarmerDashboardController`, `FarmerApiController`, `AdvisorDashboardController`, `AdvisorApiController`, `AdminDashboardController`, `AdminApiController` | `FarmerDashboardServiceImpl`, `AdvisorDashboardServiceImpl`, `AdminDashboardServiceImpl` | All dashboard aggregate queries | Yes | Yes | No | Partial | `PARTIALLY COMPLETED` | Dashboards work; `AdvisorApiController` lacks REST endpoints for articles, disease guidance/images & availability (`README.md:93` stale); `AdminApiController` lacks crop/commodity/announcement/sync REST APIs. |
| 6 | **Farm & Plot / Field Management** | `farmer/farms.html`, `farm-detail.html` | `FarmCropController`, `FarmCropApiController` | `FarmManagementServiceImpl` | `farms`, `fields` (V1, V5) | Yes | Yes | No | Yes | `COMPLETED` | Create/edit/archive farms & fields, quota enforcement, ownership-scoped queries verified in `FarmManagementServiceImplTest` & `FarmCropSecurityWebTest`. |
| 7 | **Crop Catalogue, Cycles & Activity Timeline** | `farmer/crops.html`, `crop-cycle-detail.html`, `reports.html` | `FarmCropController`, `FarmCropApiController` | `CropManagementServiceImpl`, `CropReminderScheduler` | `crops` (9 seeded V5+V11), `crop_cycles`, `crop_activities` | Yes | Yes | No | Yes | `COMPLETED` | Multi-stage timelines, expected vs actual yield, activity completion & automated reminders tested in `CropManagementServiceImplTest` & `CropReminderSchedulerTest`. |
| 8 | **Personalized Crop Recommendation Engine** | None | None | None | Schema columns exist on `crops` (`suitable_soil_types`, `water_requirement`, `min/max_temp_celsius`) | No | No | No | No | `MISSING` | `Crop` schema holds agronomic bounds, but zero service/controller/UI logic matches farmer soil/irrigation/weather to recommend suitable crops. |
| 9 | **Farm Operations (Labour, Inventory & Equipment)** | `farmer/operations.html` | `FarmOperationsController`, `FarmOperationsApiController` | `FarmOperationsServiceImpl` | `labour_records`, `inventory`, `equipment` (V1) | Yes | Yes | No | Yes | `COMPLETED` | Full CRUD, wage mark-paid, inventory stock delta, equipment maintenance logging tested in `FarmOperationsServiceImplTest` & `FarmOperationsSecurityWebTest`. |
| 10 | **Real-Time Weather Forecast & Severe Alerts** | `farmer/weather.html` | `WeatherController`, `WeatherApiController` | `WeatherIntegrationServiceImpl`, `OpenMeteoWeatherAdapter`, `ImdWeatherAdapter`, `SmartAlertScheduler` | `weather_records` (V1, V6), `WeatherRecordRepository` | Yes | Yes | Open-Meteo Only | No | `PARTIALLY COMPLETED` | Open-Meteo `200 OK` live-verified; IMD disabled/unconfigured; **BUG:** `SmartAlertScheduler.java:216,238,240` throws NPE when `FarmerProfile` is `null`; no historical weather trend view. |
| 11 | **APMC Market Prices Search, Comparison & Price Alerts** | `farmer/market-prices.html`, `notification-preferences.html` | `MarketPriceController`, `MarketPriceApiController` | `MarketPriceIntegrationServiceImpl`, `DataGovMarketAdapter`, `SmartAlertScheduler` | `market_locations`, `commodities`, `market_prices` (V1, V6), `market_price_alerts` (V9) | Yes | Yes | No (key unset) | No | `PARTIALLY COMPLETED` | Search, cross-market compare & target alerts coded/mock-tested, but `DATA_GOV_API_KEY` missing & `MARKET_SYNC_ENABLED=false` (empty local market data); no historical date-range price chart. |
| 12 | **Admin Market Price Manual Sync Endpoints** | No trigger button on `admin-dashboard.html` | `MarketPriceController.triggerAdminSync`, `MarketPriceApiController.sync` | `MarketPriceIntegrationServiceImpl.syncMarketPrices` | `market_prices`, `market_locations`, `commodities` | Yes | Tested only negative 403 | Broken (`403`) | No | `IMPLEMENTED BUT NOT WORKING` | **Broken Security Route Conflict:** `SecurityConfig.java:72,119` limits `/api/farmer/**` & `/farmer/**` to `ROLE_FARMER`, blocking `ROLE_ADMIN` before `@PreAuthorize("hasRole('ADMIN')")` runs. |
| 13 | **AI Crop Disease Identification & Advisor Review** | `farmer/diseases.html`, `disease-detail.html`, `advisor-dashboard.html` | `DiseaseController`, `DiseaseApiController`, `AdvisorDashboardController`, `AdminApiController` | `DiseaseIdentificationServiceImpl`, `PlantIdDiseaseAdapter`, `HuggingFacePlantDiseaseAdapter`, `SecureImageStorageService` | `disease_records`, `disease_catalogue` (6 seeded V7+V11), `ai_provider_configs` | Yes | Yes | No (AI off) | Partial | `PARTIALLY COMPLETED` | Image upload, magic-byte validation, rate/quota checks & Advisor review work; AI providers disabled & keys missing; `SecurityConfig:99` sets `camera=()`; ephemeral `/app/uploads` in Render. |
| 14 | **Govt Schemes Eligibility, Document Vault & Admin Governance** | `farmer/schemes.html`, `scheme-detail.html`, `admin/schemes.html` | `SchemeController`, `SchemeApiController`, `AdminSchemeController`, `AdminSchemeApiController` | `GovernmentSchemeServiceImpl`, `SchemeEligibilityServiceImpl`, `MySchemeIntegrationAdapter` (unused!), `SecureDocumentStorageService` | `government_schemes` (8 seeded V8), `farmer_scheme_applications`, `farmer_scheme_documents` | Yes | Yes | No | Partial | `PARTIALLY COMPLETED` | Rule matching, AES-256-GCM vault & application tracking work; `MySchemeIntegrationAdapter` disconnected (`0` callers); `DOCUMENT_ENCRYPTION_KEY` unset locally & no persistent disk in `render.yaml`. |
| 15 | **Farm Financial Management, Receipts & Export** | `farmer/finance.html`, `finance-edit.html` | `FinanceController`, `FinanceApiController` | `FinancialManagementServiceImpl`, `SecureDocumentStorageService` | `farmer_expenses` (V1, V9) | Yes | Yes | No | Partial | `PARTIALLY COMPLETED` | CRUD, P&L by crop/farm, encrypted receipts & formula-safe CSV export work; **no Chart.js visual charts** (only tables/progress bars); no PDF export. |
| 16 | **Multilingual Voice Assistant & External Agronomy AI** | `farmer/assistant.html`, `voice-assistant.js` | `VoiceAssistantController`, `VoiceAssistantApiController` | `VoiceAssistantServiceImpl`, `VoiceIntentClassifier`, `ExternalAgronomyLlmAdapter` | Reads grounded DB data; no audio saved | Yes | Yes | No (LLM off) | Partial | `PARTIALLY COMPLETED` | Web Speech API (`SpeechRecognition`/`SpeechSynthesis`) + 10 intents + confirmation workflow implemented; Gemini LLM disabled & key unset; dependent on browser SpeechRecognition support. |
| 17 | **Notification Center, Quiet Hours & Channel Delivery** | `farmer/notifications.html`, `notification-preferences.html` | `NotificationCenterController`, `NotificationApiController` | `NotificationCenterServiceImpl`, `NotificationDispatchServiceImpl`, `SmtpEmailGateway`, `HttpSmsGateway` | `notifications`, `notification_preferences`, `notification_delivery_attempts` (V9) | Yes | Yes | No | Partial | `PARTIALLY COMPLETED` | In-app notifications, quiet hours, email dispatch/retries implemented; **SMS alert delivery not wired** (`NotificationDispatchServiceImpl:93-95,142` ignores `smsEnabled`); SMTP creds unset. |
| 18 | **Multilingual UI Localization (`i18n`)** | Language toggle in `farmer-dashboard.html` | `WebMvcConfig`, `FarmerDashboardController.switchLanguage` | `LocaleChangeInterceptor` + `SessionLocaleResolver` | `messages.properties` (`en`), `messages_kn.properties` (`kn`) | Partial | No | No | No | `PARTIALLY COMPLETED` | Only `en` and `kn` bundles exist (no `hi`, `te`, `ta` bundles despite select dropdowns); dashboard toggle flips `en`/`kn` only; stale `"Phase 5"` text in `messages*.properties:6,8`; subpages mixed English. |
| 19 | **PWA Installability & Offline Support** | `manifest.webmanifest`, `sw.js` | `SecurityConfig` permits `/manifest.webmanifest`, `/sw.js` | None (self-unregistering `sw.js`) | None | Partial | No | Broken | No | `IMPLEMENTED BUT NOT WORKING` | `sw.js:6-11` deletes caches & unregisters itself; `manifest.webmanifest` lacks `icons`; only 2/33 templates link manifest; zero local Bootstrap CSS/Icons (100% CDN). |
| 20 | **API Documentation (Swagger / OpenAPI 3)** | None | None | None | None | No | No | No | No | `MISSING` | No `springdoc-openapi` dependency; static `API_REFERENCE.md` has drift (`includeArchived` vs `showArchived`, `/api/advisor/articles/**` phantom doc, unreachable `/sync`). |

---

## Section E: Database Audit

### 1. Flyway Migrations Inventory (`V1`–`V11`, Preserved Untouched)
All 11 migration scripts under `src/main/resources/db/migration/` follow sequential versioning (`V1` through `V11`) and collectively define **37 tables** (36 `@Entity` classes + `user_roles` join table):

| Migration File | Schema / Data Changes Observed | Reference Seeded Data |
| --- | --- | --- |
| `V1__init_schema.sql` | Creates **27 core tables**: `tenants`, `subscription_plans`, `subscriptions`, `roles`, `users`, `user_roles`, `otp_verifications`, `farmer_profiles`, `advisor_profiles`, `farms`, `fields`, `crops`, `crop_cycles`, `crop_activities`, `weather_records`, `market_locations`, `commodities`, `market_prices`, `disease_records`, `government_schemes`, `farmer_expenses`, `labour_records`, `inventory`, `equipment`, `notifications`, `advisor_queries`, `audit_logs` | Schema only |
| `V2__seed_core_reference_data.sql` | Core SaaS platform reference records | `1` tenant (`DEFAULT_PLATFORM`), `3` plans (`FREE_FARMER`, `FPO_STANDARD`, `ENTERPRISE_AGRI`), `1` subscription, `3` roles (`ROLE_ADMIN`, `ROLE_FARMER`, `ROLE_ADVISOR`) |
| `V3__auth_tokens_and_security.sql` | Creates `verification_tokens` (+ `idx_otp_cooldown_lookup`) | Schema only |
| `V4__phase3_dashboard_enhancements.sql` | Adds availability columns to `advisor_profiles`; creates `advisor_articles`, `agricultural_announcements` | Schema only |
| `V5__phase4_farm_and_crop_management.sql` | Extends `farms`, `fields`, `crops`, `crop_cycles`, `crop_activities` | **8 crops** (`Ragi`, `Paddy`, `Maize`, `Tur`, `Groundnut`, `Tomato`, `Sugarcane`, `Jowar`) |
| `V6__phase5_weather_and_market_integration.sql` | Adds freshness, record type, dedup constraint `uk_weather_dedup`, `source_record_key` `uk_market_prices_source_key` to `weather_records` & `market_prices` | Schema only |
| `V7__phase6_crop_disease_identification.sql` | Creates `disease_catalogue`, `ai_provider_configs`; extends `disease_records` | `1` default AI config (`NONE`, `enabled=FALSE`, threshold `0.55`), **4 diseases** (`RICE_BLAST`, `RAGI_BLAST`, `TOMATO_EARLY_BLIGHT`, `HEALTHY_LEAF`) |
| `V8__phase7_government_schemes_and_eligibility.sql` | Creates `farmer_scheme_applications`, `farmer_scheme_documents`; extends `farmer_profiles` & `government_schemes` | **8 verified official schemes** (`PM_KISAN`, `PMFBY_CROP_INSURANCE`, `KA_KRISHI_BHAGYA`, `SMAM_AGRI_MACHINERY`, `PMKSY_MICRO_IRRIGATION`, `KISAN_CREDIT_CARD`, `KA_FRUITS_ID`, `MYSCHEME_HORTI_LIVESTOCK`) |
| `V9__phase9_financial_and_notification_system.sql` | Extends `farmer_expenses` & `notifications`; creates `notification_preferences`, `market_price_alerts`, `notification_delivery_attempts` | Schema only |
| `V10__phase10_tenant_and_subscription_enhancements.sql` | Adds `expiry_reminder_sent_at` + `idx_subscriptions_status_end_date` to `subscriptions` | Schema only |
| `V11__add_chilli_crop_and_disease_reference.sql` | Idempotent `WHERE NOT EXISTS` seed inserts | **1 crop** (`Chilli`) + **2 diseases** (`CHILLI_LEAF_CURL`, `CHILLI_ANTHRACNOSE`) |

### 2. Schema, Entity Mapping & Runtime Findings
- **Entity vs. Schema Alignment:** `spring.jpa.hibernate.ddl-auto=validate` is enforced across `application.properties`, matching all 36 `@Entity` classes and `user_roles`. Every `@Entity` has a corresponding repository interface in `com.krushimitra.repository`.
- **Historical Data Gap (`market_prices` / `weather_records`):** `MarketPriceRepository` only exposes `searchMarketPrices` (exact `priceDate` or ungrouped pagination) and `findForMarketComparison`; there is no date-range trend aggregation query for historical mandi price graphs. `WeatherRecordRepository` lacks multi-day historical log range queries for analytics.
- **Unpopulated Seeded Domain Tables:** `market_locations`, `commodities`, `market_prices`, and `weather_records` have `0` pre-seeded dummy rows in Flyway (intentional anti-mock design; `MarketLocation`, `Commodity`, and `MarketPrice` rows are dynamically created during `DataGovMarketAdapter` / `MarketPriceIntegrationServiceImpl` sync).
- **Live MySQL Database Verification:** `NOT VERIFIED` during this read-only audit because the sandboxed CLI blocks host MySQL socket connections (`mysql` task did not connect inside sandbox).

---

## Section F: External API Status

All HTTP adapters share `ResilientHttpClientHelper` (timeouts, retries on `5xx`/`IOException` only—never `4xx`, structured `401`/`403`/`429`/`4xx`/`5xx` classification) and `ExternalCredentialSanitizer` (strips accidental quotes/whitespace and rejects placeholder strings).

| Provider / Adapter | Auth Header / Format | Env Variables Inspected | Code Readiness | Env Config State | Live Check Status | Gaps / Blockers |
| --- | --- | --- | --- | --- | --- | --- |
| **Open-Meteo (`OpenMeteoWeatherAdapter`)** | None (public free) or `?apikey=` | `WEATHER_OPEN_METEO_ENABLED`, `WEATHER_API_KEY` | Ready & Unit Tested | `dev`: `open-meteo-enabled=true`; `WEATHER_API_KEY` unset | **PASSED (`200 OK`)** via `LiveExternalApiConnectivityTest.verifyLiveUnauthenticatedOpenMeteo` (`BypassSandbox: true`) | Works for forecast/current; disabled by default in `application.properties` (`false`) unless `dev` or env overrides (`render.yaml` sets `true`). |
| **IMD Weather (`ImdWeatherAdapter`)** | `POST /api/oauth/token.php` (`X-API-KEY`) -> `Authorization: Bearer <jwt>` + IP/email/password | `WEATHER_IMD_ENABLED`, `WEATHER_IMD_EMAIL`, `WEATHER_IMD_PASSWORD`, `WEATHER_IMD_API_KEY` | Ready & Unit Tested | Disabled (`false`); all creds missing in OS env | `NOT VERIFIED` | Needs official IMD API onboarding & credentials. |
| **data.gov.in Agmarknet (`DataGovMarketAdapter`)** | Query `?api-key=<key>` | `MARKET_SYNC_ENABLED`, `DATA_GOV_API_KEY` | Ready & Unit Tested | Disabled (`false`); `DATA_GOV_API_KEY` missing in OS env | **SKIPPED** in `LiveExternalApiConnectivityTest` (Assumption false) | Even if enabled, Admin manual `/sync` endpoints fail `403` due to `SecurityConfig` bug. |
| **Kindwise Plant.id (`PlantIdDiseaseAdapter`)** | Header `Api-Key: <key>` (guards against `hf_` prefix collisions) | `DISEASE_PLANTID_ENABLED`, `DISEASE_PLANTID_KEY` | Ready & Unit Tested | Disabled (`false`); keys missing in OS env | `NOT VERIFIED` | Must configure key AND enable via Admin AI Settings / env. |
| **Hugging Face Crop ViT (`HuggingFacePlantDiseaseAdapter`)** | `Authorization: Bearer <hf_...>` | `DISEASE_HF_ENABLED`, `DISEASE_HF_KEY`, `DISEASE_HF_URL` | Ready & Unit Tested | Disabled (`false`); `DISEASE_HF_KEY` missing in OS env | `NOT VERIFIED` | Falls back cleanly to Advisor-First review mode when disabled. |
| **myScheme API Setu (`MySchemeIntegrationAdapter`)** | Headers `X-APISETU-APIKEY` + optional `X-APISETU-CLIENTID` | `MYSCHEME_API_ENABLED`, `MYSCHEME_API_KEY`, `MYSCHEME_CLIENT_ID` | **Disconnected** (`0` callers) | Disabled (`false`); keys missing in OS env | `NOT VERIFIED` | Adapter exists and passes unit test (`MySchemeIntegrationAdapterTest`), but `GovernmentSchemeServiceImpl` & schedulers never call it. |
| **Gemini Agronomy LLM (`ExternalAgronomyLlmAdapter`)** | Header `x-goog-api-key: <key>` (anonymized query only) | `ASSISTANT_LLM_ENABLED`, `ASSISTANT_LLM_KEY`, `ASSISTANT_LLM_URL` | Ready & Unit Tested | Disabled (`false`); `ASSISTANT_LLM_KEY` missing in OS env | **SKIPPED** in `LiveExternalApiConnectivityTest` (Assumption false) | Falls back cleanly to local crop/disease/advisor knowledge + KVK prompt. |
| **SMTP Email (`SmtpEmailGateway`)** | Spring Mail SMTP TLS (`MAIL_USERNAME`, `MAIL_PASSWORD`) | `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD` | Ready (dev logs preview instead of failing) | Creds missing in OS env | `NOT VERIFIED` | Dev profile prints email links to logs; real emails require SMTP credentials (`management.health.mail.enabled=false`). |
| **SMS Gateway (`HttpSmsGateway`)** | Configurable header/prefix (default `Authorization: Bearer`) | `SMS_API_URL`, `SMS_API_KEY` | Ready for OTP only; **disconnected for alerts** | Missing in OS env | `NOT VERIFIED` | Only invoked by `AuthServiceImpl.sendFarmerOtp`; ignored by `NotificationDispatchServiceImpl`. |

---

## Section G: Security Findings

| ID | Severity | Finding & Affected Code | Evidence | Impact & Remediation Direction |
| --- | :---: | --- | --- | --- |
| **SEC-01** | **HIGH** | **Farmer Mobile Login Brute-Force Lockout Bypass** (`AuthenticationEventListener.java:40-48`) | `onAuthenticationFailure()` queries ONLY `findByEmailIgnoreCaseAndTenantId` / `findByEmailIgnoreCase`. Farmers signing in via 10-digit mobile number are resolved by `CustomUserDetailsService` via `findByMobileNumber`, so failed mobile logins never increment `failedLoginAttempts` or set `lockedUntil`. | Allows unlimited password guessing against Farmer accounts. Normalize numeric mobile identifiers with `PhoneNumberUtils.normalizeIndianMobile` and look up by `findByMobileNumberAndTenantId` / `findByMobileNumber`. |
| **SEC-02** | **HIGH** | **Unhandled Exceptions in Servlet Filters (`TenantContextFilter.java:47-53`, `JwtAuthenticationFilter.java:66`)** | `TenantContextFilter` calls `resolveActiveTenantByCodeOrDefault` outside `@ControllerAdvice`; `JwtAuthenticationFilter` calls `resolveActiveTenantById` outside its `catch (JwtException \| IllegalArgumentException)` block. | Sending an unknown `X-Tenant-Code` / `?tenantCode=` or a JWT belonging to a suspended/missing tenant throws `ResourceNotFoundException`/`TenantIsolationException` at the filter layer (unhandled `500` instead of clean `401`/`403` JSON or redirect). |
| **SEC-03** | **HIGH** | **Admin Routes Shadowed Under `/farmer/**` & `/api/farmer/**` (`SecurityConfig.java:72,119`)** | `MarketPriceController` (`/farmer/market-prices/sync`) and `MarketPriceApiController` (`/api/farmer/market-prices/sync`) specify `@PreAuthorize("hasRole('ADMIN')")`, but `SecurityConfig` enforces `.hasRole("FARMER")` on those URL prefixes before method security executes. | Administrators receive `403 Forbidden` when attempting manual market price sync (`WeatherAndMarketSecurityWebTest:117` checks admin blocked on `/api/farmer/weather`, masking `/sync`). Move sync endpoints under `/admin/market-prices/sync` and `/api/admin/market-prices/sync`. |
| **SEC-04** | **HIGH** | **Plaintext Dev Credentials Stored in Tracked Files (`application-dev.properties:14-19`, `README.md:69-71`)** | Non-secret placeholders are absent in `application-dev.properties`, which embeds plaintext local DB credentials and default bootstrap administrator credentials. | If deployed with `dev` profile active or exposed from repo history, default admin/DB credentials are compromised. Replace with environment variable placeholders and rotate local dev secrets. |
| **SEC-05** | **MEDIUM** | **Camera Blocked by `Permissions-Policy` Header (`SecurityConfig.java:99`)** | Sets `permissionsPolicyHeader("geolocation=(self), microphone=(self), camera=()")`. | Blocks live in-browser camera (`getUserMedia`) capture for leaf disease photography (`camera=(self)` needed if browser viewfinder is added; `<input type="file" capture="environment">` still works on most phones). |
| **SEC-06** | **MEDIUM** | **Ephemeral JWT & Document Encryption Keys When Env Vars Unset (`JwtTokenProvider`, `SecureDocumentStorageService.java:71-79`)** | `SecureDocumentStorageService` generates a random in-memory AES-256 key in `dev`/`test` (causing previously encrypted dev documents/receipts to become unreadable after restart) and throws on `prod` startup if `DOCUMENT_ENCRYPTION_KEY` is missing; `JwtTokenProvider` warns and generates an ephemeral key in dev/test (`AuthViewControllerTest` log). | Configure persistent `JWT_SECRET` and `DOCUMENT_ENCRYPTION_KEY` across dev (`.env` / Eclipse Launch Config, git-ignored) and prod environments. |
| **SEC-07** | **LOW** | **Verified Protections Working Well** | `@PreAuthorize`, `TenantIsolationGuard`, ownership-scoped JPA queries (`findByIdAndTenantIdAndFarmerId`), CSV formula neutralization (`=+-@\t\r` escaping in `FinancialManagementServiceImpl:516-525`), AES-256-GCM encryption at rest, magic-byte file upload validation, BCrypt-12, CSRF cookies (`CookieCsrfTokenRepository`), `Cache-Control: no-store` on private downloads, and sanitized external logs. | Maintain existing ownership/tenant tests (`SecurityAuthorizationAndTenantIsolationTest`, `Phase9FinanceAndNotificationSecurityWebTest`, `SchemeSecurityWebTest`). |

---

## Section H: Frontend / UI Findings

1. **Login Page Redesign Gap (`login.html`, `login-motion.js`, `AuthViewController`):**
   - `login.html` currently renders **4 role tabs** (`Farmer`, `Advisor`, `Admin`, `Other / Org`), an **optional Farmer Mobile OTP drawer** (`#optionalOtpDrawer` posting to `/auth/farmer/send-otp` & `/auth/farmer/verify-otp`), and a CSS Ken Burns image (`login-farm-sunrise.jpg`) layered with a `<canvas id="kmAgriVideoCanvas">` rather than an actual full-screen HTML5 `<video autoplay muted loop playsinline>` asset with reduced-motion fallback.
   - This diverges from the requested Login Redesign (removal of Farmer OTP login/registration flows, video background, and 3 distinct role cards for Farmer / Advisor / Admin).
2. **Broken PWA & Offline Capability (`sw.js`, `manifest.webmanifest`, Templates):**
   - `src/main/resources/static/sw.js` literally clears all caches and unregisters itself (`self.registration.unregister()`).
   - No JS file or HTML template calls `navigator.serviceWorker.register(...)`.
   - `manifest.webmanifest` defines no `icons` array (`192x192`, `512x512` PNGs missing from `static/images/`), failing Chromium/Android PWA installability checks.
   - Only `auth/login.html` and `dashboard/farmer-dashboard.html` include `<link rel="manifest" ...>`; the other 31 templates omit it.
   - All 33 HTML templates reference `https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/...` and `bootstrap-icons@1.11.3` with zero vendored/cached local assets, rendering unstyled/broken UI offline.
3. **Data Visualization & Charts Absent:**
   - Despite headings like `"Monthly Income vs Expense Trend"` in `farmer/finance.html:270`, **zero Chart.js / canvas charts** are used for Farm Finance, Market Price History, Weather Trends, or Admin Analytics; visualizations use plain HTML tables and CSS progress bars only.
4. **Incomplete Multilingual (`i18n`) Coverage:**
   - Only `messages.properties` (`en`) and `messages_kn.properties` (`kn`) exist (`51` keys each).
   - Dropdowns in `register-farmer.html`, `notification-preferences.html`, `admin/tenants.html`, and `advisor-dashboard.html` advertise `hi` (Hindi), `te` (Telugu), `ta` (Tamil), and `mr` (Marathi), yet no corresponding `messages_*.properties` files exist—falling back to English.
   - `farmer-dashboard.html:20` locale toggle strictly flips `en` <-> `kn`.
   - `messages.properties:6,8` and `messages_kn.properties:6,8` still display stale text referencing `"Phase 5"`.
   - Most sub-pages (`farms.html`, `crops.html`, `operations.html`, `market-prices.html`, `advisor-dashboard.html`, `admin-dashboard.html`) contain predominantly hardcoded English headings/labels.
5. **Broken Links / Anchor Check Result:**
   - All `th:href`/`th:action` URLs across all 33 templates and Java `actionUrl` values (e.g., `/farmer/dashboard#advisor-section`, `/farmer/cycles/{id}`, `/farmer/schemes/{id}`) map cleanly to valid controller routes and section IDs—**except** `/farmer/market-prices/sync`, which has no UI button and returns `403` for Admins.

---

## Section I: Testing Results

### 1. Automated Test Suite Execution (Current Session)
- **Offline Unit + MockMvc Suite (`$env:JAVA_HOME='C:\Program Files\Java\jdk-27.0.1.1'; .\mvnw.cmd -o test`):**
  - **Result:** **Tests run: `122`, Failures: `0`, Errors: `0`, Skipped: `0`** (`BUILD SUCCESS`, Total time `28.854 s`, `42` test classes executed, `live-api` tag excluded by `pom.xml:25,199`).
  - **Coverage Breakdown:**
    - `11` `@WebMvcTest` controller/security slice tests (`38` tests): `AuthViewControllerTest` (`7`), `FarmCropSecurityWebTest` (`3`), `HomeControllerTest` (`3`), `WeatherAndMarketSecurityWebTest` (`2`), `AdminTenantWebSecurityTest` (`2`), `DiseaseSecurityWebTest` (`4`), `FarmOperationsSecurityWebTest` (`1`), `Phase9FinanceAndNotificationSecurityWebTest` (`2`), `SchemeSecurityWebTest` (`4`), `SecurityAuthorizationAndTenantIsolationTest` (`8`), `VoiceAssistantSecurityWebTest` (`2`).
    - `6` integration adapter tests with `MockRestServiceServer` (`16` tests): `DataGovMarketAdapterTest` (`1`), `DiseaseAiAdaptersTest` (`4`), `ExternalAgronomyLlmAdapterTest` (`1`), `ExternalApiAuthAndErrorHandlingTest` (`7`), `MySchemeIntegrationAdapterTest` (`1`), `WeatherAdaptersTest` (`2`).
    - `5` scheduler unit tests (`7` tests): `CropReminderSchedulerTest` (`2`), `ExternalDataSyncSchedulerTest` (`1`), `SchemeReminderSchedulerTest` (`1`), `SmartAlertSchedulerTest` (`2`), `SubscriptionLifecycleSchedulerTest` (`1`).
    - `17` service unit tests + `VoiceIntentClassifierTest` (`3`), `TenantIsolationGuardTest` (`4`), `SecureDocumentStorageServiceTest` (`3`) (`61` tests total across service/utility classes).
- **Live External API Connectivity (`LiveExternalApiConnectivityTest`, `-Dtest.excludedGroups=NONE`):**
  - Inside Standard Sandbox Mode: Errored (`UnknownHostException: api.open-meteo.com`) because network access is blocked in sandbox.
  - With Network Access (`BypassSandbox: true`): **Tests run: `3`, Failures: `0`, Errors: `0`, Skipped: `2`** (`BUILD SUCCESS`, `1.398 s`). `verifyLiveUnauthenticatedOpenMeteo` **PASSED**; `verifyLiveDataGovMarketApiIfConfigured` and `verifyLiveGeminiAgronomyIfConfigured` **SKIPPED** cleanly because `DATA_GOV_API_KEY` and `ASSISTANT_LLM_KEY` are unset.

### 2. Major Testing Gaps & Blind Spots
1. **Zero `@SpringBootTest` Full Context Tests:** Full application wiring, `Flyway` migrations on real MySQL, `AdminBootstrapRunner`, and filter-chain interactions (`TenantContextFilter` -> `SecurityConfig` -> `GlobalExceptionHandler`) are never verified by automated tests.
2. **Zero `@DataJpaTest` / Database Integration Tests:** Although `spring-boot-starter-data-jpa-test` and `spring-boot-starter-flyway-test` are in `pom.xml:132-140`, there are `0` repository/JPQL/Flyway tests—every repository call in the 122 passing tests is mocked with Mockito.
3. **Proven Test Blind Spot Example:** `SmartAlertSchedulerTest:135` always supplies a non-null `FarmerProfile`, so the real `NullPointerException` at `SmartAlertScheduler.java:216,238,240` (when `prof == null` and farm fallback runs) passed undetected.
4. **Security Route Blind Spot:** `WeatherAndMarketSecurityWebTest:115` verifies only that a `FARMER` gets `403` on `POST /api/farmer/market-prices/sync`, never testing whether `ADMIN` actually gets `200` (which fails with `403` due to `SecurityConfig:72`).
5. **Zero Frontend / Browser E2E Tests:** No Playwright/Selenium tests verify Thymeleaf rendering, CSRF JS `fetch()` submissions, responsive layout, or Web Speech API fallbacks.

---

## Section J: Production Readiness

| Area | Readiness Assessment | Critical Blockers Before Live Production |
| --- | --- | --- |
| **Application & Runtime Packaging** | **Mostly Ready** | Multi-stage `Dockerfile` (`eclipse-temurin:25-jre`, non-root `appuser`) and `application-prod.properties` (graceful shutdown `20s`, error details hidden, compression enabled) are solid. |
| **File Storage Persistence (`PRODUCTION GAP`)** | **NOT READY** | `render.yaml` has no persistent disk mounted to `/app/uploads`; `SecureImageStorageService` (disease images) and `SecureDocumentStorageService` (financial receipts & scheme documents) store files locally on ephemeral container disk, causing permanent data loss on every redeploy/restart. |
| **Secrets & Environment Configuration** | **NOT READY** | Required `prod` env vars (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `APP_BASE_URL`, `CORS_ALLOWED_ORIGINS`, `JWT_SECRET`, `DOCUMENT_ENCRYPTION_KEY`, `ADMIN_BOOTSTRAP_*`) must be provisioned; `application-dev.properties` & `README.md` currently contain plaintext dev credentials. |
| **Functional Completeness & Critical Bugs** | **NOT READY** | Must resolve `P0` defects (`AuthenticationEventListener` mobile lockout bypass, filter exception handling, `SmartAlertScheduler` NPE, Admin market sync `403` route bug) and wire live provider keys or clearly scope active features. |
| **External Integrations & Notifications** | **Partial** | Only Open-Meteo is active; `MAIL_*` SMTP, `DATA_GOV_API_KEY`, `DISEASE_*`, `ASSISTANT_LLM_KEY`, `SMS_API_*` are unconfigured; general SMS alert channel is not wired; `MySchemeIntegrationAdapter` is orphaned. |
| **PWA / Rural Low-Connectivity Support** | **NOT READY** | CDN-only Bootstrap assets + self-unregistering `sw.js` mean rural farmers on weak/offline connections cannot load cached UI views. |
| **Monitoring, Backups & Observability** | **Basic Only** | Actuator exposes `/actuator/health` & `/actuator/info` only (`management.health.mail.enabled=false`); no Prometheus/metrics endpoint, structured JSON logging, automated MySQL backup policy verification, or rate-limiting filter on public auth/API endpoints. |

---

## Section K: REMAINING WORK — PRIORITY-WISE

### `P0` — Critical Bugs, Security & Data-Safety Fixes (Immediate Must-Fix)

| Task ID | Task & Exact Scope | Affected Files / Classes | Dependencies | Complexity | Verification Steps |
| --- | --- | --- | --- | :---: | --- |
| **KM-P0-01** | **Fix Farmer Mobile Brute-Force Lockout Bypass:** Look up user by normalized mobile number (`PhoneNumberUtils.normalizeIndianMobile`) when `identifier` is not an email during bad-credential events, incrementing `failedLoginAttempts` & enforcing `lockedUntil`. | `AuthenticationEventListener.java` | None | **S** | Add unit tests for failed mobile login -> account locks on attempt `5`; verify `audit_logs` records `LOGIN_FAILED` and `ACCOUNT_LOCKED`. |
| **KM-P0-02** | **Fix Unhandled Filter Exceptions (`TenantContextFilter` & `JwtAuthenticationFilter`):** Catch `ResourceNotFoundException` / `TenantIsolationException` in filters and return clean HTTP `401`/`403` JSON for `/api/**` or redirect/error page for MVC routes instead of unhandled `500`. | `TenantContextFilter.java`, `JwtAuthenticationFilter.java` | None | **S** | MockMvc test sending unknown `X-Tenant-Code` and JWT for a `SUSPENDED` tenant asserting structured `403`/`401` (not `500`). |
| **KM-P0-03** | **Fix `NullPointerException` in `SmartAlertScheduler`:** Replace `prof.getDistrict()` and `prof.getState()` at lines `216`, `238`, and `240` with resolved local `district` and `state` variables. | `SmartAlertScheduler.java:193-249` | None | **S** | Extend `SmartAlertSchedulerTest` with a test case where `farmerProfileRepository` returns `Optional.empty()` and `farmRepository` provides `Karnataka`/`Mandya`. |
| **KM-P0-04** | **Fix Admin Market Price Sync `403` Conflict:** Move Admin manual sync routes out of `/farmer/**` & `/api/farmer/**` into `/admin/market-prices/sync` (`AdminDashboardController`) and `/api/admin/market-prices/sync` (`AdminApiController` or relocated mapping), and add sync button on `admin-dashboard.html`. | `SecurityConfig.java`, `MarketPriceController.java`, `MarketPriceApiController.java`, `AdminDashboardController.java`, `admin-dashboard.html`, `API_REFERENCE.md` | None | **S** | Update `WeatherAndMarketSecurityWebTest` to assert `ADMIN` receives `200`/`302` and `FARMER`/`ADVISOR` receive `403`. |
| **KM-P0-05** | **Remove Plaintext Dev Credentials From Tracked Files:** Replace hardcoded `dev` DB & bootstrap admin passwords in `application-dev.properties` and `README.md` with `${...}` placeholders / local git-ignored override instructions. | `application-dev.properties`, `README.md` | None | **S** | Verify `git`/`grep` scan finds zero plaintext passwords; boot `dev` profile cleanly using env vars or local override file. |
| **KM-P0-06** | **Configure Persistent File Storage for Production:** Add persistent disk volume (or S3-compatible object storage adapter) in `render.yaml` & `SecureImageStorageService`/`SecureDocumentStorageService` so uploads survive restarts. | `render.yaml`, `SecureDocumentStorageService.java`, `SecureImageStorageService.java` | Hosting infra | **M** | Verify upload -> container restart -> image/receipt/document still downloads cleanly with configured `DOCUMENT_ENCRYPTION_KEY`. |

### `P1` — Core Functional Gaps, Login Redesign & Disconnected Features

| Task ID | Task & Exact Scope | Affected Files / Classes | Dependencies | Complexity | Verification Steps |
| --- | --- | --- | --- | :---: | --- |
| **KM-P1-01** | **Execute Login Redesign & Remove Farmer OTP Flows:** Remove OTP login/registration UI, `/auth/farmer/send-otp`, `/auth/farmer/verify-otp`, `/api/auth/farmer/send-otp`, `/api/auth/farmer/verify-otp` (retaining password-reset/verification unrelated to OTP login), fix stale `"OTP sent"` message in `AuthApiController:63`, replace 4 tabs with **3 role cards** (`Farmer`, `Advisor`, `Admin`), and embed locally hosted agricultural `<video autoplay muted loop playsinline>` with poster fallback & reduced-motion support. | `login.html`, `login-motion.js`, `app.css`, `AuthViewController.java`, `AuthApiController.java`, `AuthService.java`, `AuthServiceImpl.java`, `static/video/` | Local licensed video asset | **L** | Update `AuthViewControllerTest` & `AuthServiceImplTest`; verify `/auth/login` displays 3 role cards, mobile/email+password works, zero broken OTP links remain. |
| **KM-P1-02** | **Build Farmer & Advisor Profile Management (`/farmer/profile`, `/advisor/profile` + REST APIs):** Allow farmers to edit village/taluk/district/pincode/land/soil/irrigation/language/KYC fields and password; allow advisors to edit qualification, specialization, experience, bio, languages spoken, registration number, and password. | New `ProfileController`, `ProfileApiController`, `ProfileService*`, `farmer/profile.html`, `advisor/profile.html` | `KM-P0-01` | **M** | MockMvc security + unit tests for self-only profile updates, mobile uniqueness validation, and password verification on password change. |
| **KM-P1-03** | **Implement Personalized Crop Recommendation Engine:** Match farmer soil type, water availability, district/season, and live/recent temperature (`WeatherRecord`) against `Crop` catalogue suitability attributes (`suitableSoilTypes`, `waterRequirement`, `minTempCelsius`, `maxTempCelsius`) and explain matches cleanly. | New `CropRecommendationService*`, `FarmCropController`, `FarmCropApiController`, `farmer/crops.html` / new template | None | **M** | Unit tests covering soil/season/temperature scoring & null-weather graceful fallback; UI integration on `/farmer/crops`. |
| **KM-P1-04** | **Wire `NotificationDispatchServiceImpl` to `SmsGateway`:** Dispatch urgent/opted-in notifications (`smsEnabled=true`) via `SmsGateway`, log `NotificationDeliveryAttempt` with channel `"SMS"`, support SMS retry handling in `retryFailedDeliveries()`, and update `notification-preferences.html` label. | `NotificationDispatchServiceImpl.java`, `SmsGateway.java`, `HttpSmsGateway.java`, `notification-preferences.html` | External SMS provider creds for live test | **M** | Unit tests in `NotificationDispatchServiceImplTest` verifying SMS attempt creation, quiet-hours respect, and retry exhaustion. |
| **KM-P1-05** | **Wire `MySchemeIntegrationAdapter` Into Scheme Sync / Admin Console:** Call `MySchemeIntegrationAdapter` via a scheduled or Admin-triggered sync (`GovernmentSchemeServiceImpl` / `ExternalDataSyncScheduler`) when `myscheme-api-enabled=true`, mapping verified fields without overwriting manual Admin curations. | `GovernmentSchemeServiceImpl.java`, `ExternalDataSyncScheduler.java`, `AdminSchemeController.java`, `admin/schemes.html` | API Setu credentials for live test | **M** | Mock tests proving external sync idempotency & non-destructive merge with seeded V8 schemes. |
| **KM-P1-06** | **Complete REST API Parity for Advisor & Admin (`AdvisorApiController` & `AdminApiController`):** Add `/api/advisor/articles`, `/api/advisor/diseases`, `/api/advisor/diseases/{id}/guidance`, `/api/advisor/availability`, plus `/api/admin/crops`, `/api/admin/commodities`, `/api/admin/announcements`, `/api/admin/weather/sync`, and fix `includeArchived` vs `showArchived` doc mismatch. | `AdvisorApiController.java`, `AdminApiController.java`, `API_REFERENCE.md`, `README.md` | None | **M** | Add `@WebMvcTest` tests for every new Advisor & Admin JSON endpoint and role enforcement. |
| **KM-P1-07** | **Enable & Live-Verify Configured External APIs:** Set `DATA_GOV_API_KEY`, `DISEASE_HF_KEY`/`DISEASE_PLANTID_KEY`, `ASSISTANT_LLM_KEY`, `MAIL_*`, `SMS_API_*`, `WEATHER_IMD_*` in runtime environment (never committed) and run `LiveExternalApiConnectivityTest`. | Environment variables / Eclipse Run Config | Valid provider keys | **S** | Run `.\mvnw.cmd test -Dtest=LiveExternalApiConnectivityTest -Dtest.excludedGroups=NONE` and verify live HTTP `200 OK`. |

### `P2` — Frontend Charts, Historical Analytics, Offline PWA & Full Localization

| Task ID | Task & Exact Scope | Affected Files / Classes | Dependencies | Complexity | Verification Steps |
| --- | --- | --- | --- | :---: | --- |
| **KM-P2-01** | **Repair PWA Installability & Offline Caching:** Replace self-unregistering `sw.js` with proper cache-first static shell + network-first API/HTML strategy with offline fallback page; generate `192x192` & `512x512` PNG icons in `manifest.webmanifest`; include manifest & service worker registration across shared layout/all templates; vendor local Bootstrap 5.3.3 & Bootstrap Icons instead of relying solely on CDN. | `static/sw.js`, `static/manifest.webmanifest`, `static/vendor/`, `static/images/`, `dashboard.js`, all templates | None | **L** | Verify offline page rendering & cache hit in Chromium DevTools Application tab and Lighthouse PWA installability check. |
| **KM-P2-02** | **Add Historical Weather & Market Price Queries + Interactive Chart.js Visualizations:** Add date-range repository queries in `MarketPriceRepository` & `WeatherRecordRepository`; expose `/api/farmer/market-prices/history` & chart datasets in `FinanceController` / `MarketPriceController` / `WeatherController` using local/bundled `Chart.js` (or SVG fallback). | `MarketPriceRepository.java`, `WeatherRecordRepository.java`, `MarketPriceController.java`, `FinanceController.java`, `market-prices.html`, `weather.html`, `finance.html`, `reports.html` | `KM-P2-01` (for local Chart.js asset) | **L** | Unit tests for date-range aggregation queries + verify interactive charts render cleanly in browser. |
| **KM-P2-03** | **Complete Multilingual Resource Bundles (`hi`, `te`, `ta`, `kn`, `en`):** Clean stale `"Phase 5"` strings in `messages*.properties`, externalize hardcoded English UI strings across templates, create `messages_hi.properties`, `messages_te.properties`, `messages_ta.properties`, and upgrade language switcher from 2-way `en`/`kn` toggle to full 5-language selector. | `messages*.properties`, `farmer-dashboard.html`, sub-page `.html` templates, `WebMvcConfig.java` | Translation review | **L** | Switch `?lang=hi|te|ta|kn|en` across Farmer, Advisor, and Admin pages and assert localized labels render with UTF-8. |
| **KM-P2-04** | **Camera Permissions & Admin Dashboard Operational Controls:** Update `SecurityConfig:99` `Permissions-Policy` to `camera=(self)` (if adding browser camera capture preview); add Admin manual triggers & provider status indicators for Weather Sync, Market Sync, and Lifecycle Check directly in `admin-dashboard.html`. | `SecurityConfig.java`, `admin-dashboard.html`, `AdminDashboardController.java` | `KM-P0-04` | **S** | Test admin dashboard actions end-to-end and verify `Permissions-Policy` response header. |

### `P3` — Testing Depth, API Documentation & Production Hardening

| Task ID | Task & Exact Scope | Affected Files / Classes | Dependencies | Complexity | Verification Steps |
| --- | --- | --- | --- | :---: | --- |
| **KM-P3-01** | **Add Integration Test Suite (`@SpringBootTest` + Real DB / Flyway):** Create full-context Boot integration tests covering Flyway `V1`–`V11` validation, `AdminBootstrapRunner`, repository queries (`FarmerExpenseRepository`, `MarketPriceRepository`, `GovernmentSchemeRepository`), and end-to-end auth/tenant filter chains. | `src/test/java/com/krushimitra/integration/` (`*IT.java` / Testcontainers MySQL or dedicated test DB profile) | Docker / Test MySQL | **L** | Run integration tests proving real MySQL SQL compatibility & filter behavior without Mockito stubs. |
| **KM-P3-02** | **Add Browser E2E Verification (Playwright):** Automate smoke E2E checks for login, registration, farm/crop creation, finance ledger, disease photo upload, and admin approvals. | `e2e/` or Maven test profile | Running local app | **M** | Execute automated E2E run across key Farmer, Advisor, and Admin flows. |
| **KM-P3-03** | **Integrate OpenAPI 3 / Swagger UI (`springdoc-openapi`):** Add `springdoc-openapi-starter-webmvc-ui` gated by role/env toggle and annotate REST controllers cleanly so API docs stay auto-synchronized (eliminating `API_REFERENCE.md` drift). | `pom.xml`, `SecurityConfig.java`, `*ApiController.java` | `KM-P1-06` | **S** | Verify `/v3/api-docs` reflects all active endpoints and schemas accurately. |
| **KM-P3-04** | **Add Financial PDF Export & Public Rate Limiting:** Add lightweight PDF export endpoint (`/farmer/finance/export.pdf`) and bucket/filter rate limiting on `/api/auth/login` & `/api/auth/forgot-password` plus structured observability/Actuator health hardening. | `pom.xml`, `FinanceController.java`, `SecurityConfig.java`, `application-prod.properties` | `KM-P0-01` | **M** | Test PDF download integrity and verify HTTP `429` throttling under rapid auth bursts. |

---

## Section L: Recommended Next Development Phase

Proceed strictly in sequential stabilization gates rather than adding isolated features onto broken wiring:

1. **Phase Next-A — Security & Critical Bug Stabilization (`P0`, 2–3 Days):**
   - Execute `KM-P0-01` through `KM-P0-05` immediately (mobile lockout fix, filter exception handlers, `SmartAlertScheduler` NPE fix, relocate Admin sync endpoints out of `/farmer/**`, scrub tracked dev credentials). These require small, surgical patches and immediately eliminate runtime crashes and security loopholes.
2. **Phase Next-B — Login Page Redesign & OTP Removal (`KM-P1-01`, 3–4 Days):**
   - Because User Request #3 explicitly targets the Login UX and removal of Farmer OTP authentication/registration, deliver this cleanly next while adding the local agricultural background video and 3 role cards.
3. **Phase Next-C — Missing Domain Modules & API Wiring (`KM-P1-02` to `KM-P1-06`, 6–8 Days):**
   - Build Farmer/Advisor Profile management, Personalized Crop Recommendation engine, SMS alert dispatch integration, `MySchemeIntegrationAdapter` sync wiring, and Advisor/Admin REST API parity.
4. **Phase Next-D — Offline PWA, Charts & True 5-Language Localization (`P2`, 5–7 Days):**
   - Vendor static UI assets, activate real caching in `sw.js` + manifest icons, add Chart.js visualizations & historical market/weather analytics, and complete `hi`/`te`/`ta` resource bundles.
5. **Phase Next-E — Production Infrastructure, Persistence, Real-DB Tests & Launch (`P0-06` + `KM-P1-07` + `P3`, 5–7 Days):**
   - Provision persistent upload storage (`KM-P0-06`), configure live API keys (`KM-P1-07`), execute MySQL/Flyway integration & Playwright E2E suites (`P3`), and deploy to Render/cloud staging.

---

## Section M: Final Completion Roadmap

### Current Completion Snapshot (Evidence-Based Breakdown)
- **Overall Functional Completeness:** Based on Section D's 20 audited functional areas (`5` `COMPLETED` at 100%, `10` `PARTIALLY COMPLETED` averaging ~65% implementation/wiring, `2` `IMPLEMENTED BUT NOT WORKING`, `3` `MISSING`), core platform functionality stands at approximately **55%–60% production-ready completion** (code scaffolding and backend business logic are ~75% built, but broken offline PWA, `P0` security/runtime bugs, disconnected integrations, unconfigured API keys, missing profile/recommendation/chart features, and lack of real-DB integration tests keep production readiness below release threshold).

### Milestone & Effort Estimate

| Milestone | Scope Included | Estimated Effort | Exit Criteria |
| --- | --- | --- | --- |
| **M1: `P0` Hardening & Crash Fixes** | `KM-P0-01` .. `KM-P0-05` | **2–3 engineering days** | Mobile lockout passes tests, filter errors return `401`/`403`, weather alerts survive `null` profile, Admin sync works (`200`), zero secrets in repo |
| **M2: Cinematic Login Redesign** | `KM-P1-01` (video hero, 3 role cards, remove Farmer OTP) | **3–4 engineering days** | Legacy OTP login/registration removed everywhere; all `AuthViewControllerTest` & UI flows verified |
| **M3: Core Feature Parity & Integrations** | `KM-P1-02` .. `KM-P1-06` (Profiles, Crop Recs, SMS Alerts, myScheme sync, REST parity) | **6–8 engineering days** | Profile & recommendation features usable end-to-end; SMS & myScheme wired and unit-tested |
| **M4: Rural Offline PWA, Charts & i18n** | `KM-P2-01` .. `KM-P2-04` | **5–7 engineering days** | Lighthouse PWA installable + offline shell loads without CDN; Chart.js trends & 5-language bundles verified |
| **M5: Cloud Persistence, Live Keys & Real-DB QA** | `KM-P0-06`, `KM-P1-07`, `KM-P3-01` .. `KM-P3-04` | **5–7 engineering days** | Persistent upload storage on Render, live API tests green, MySQL/Flyway `@SpringBootTest` + E2E passing, OpenAPI docs live |
| **Total Remaining Effort** | **All P0–P3 Work** | **21–29 engineering days (~4–6 weeks for 1 engineer)** | Production launch readiness verified |
