# Krushi Mitra — REST API Reference

Base URL: `http://localhost:8080` (local dev) or your deployed HTTPS origin.

All `/api/**` routes are stateless (`Authorization: Bearer <jwt>`) and return `ApiResponse<T>`:

```json
{
  "success": true,
  "message": "OK",
  "data": {}
}
```

Multi-tenant routing header (optional for login/onboarding): `X-Tenant-Code: <TENANT_CODE>`

---

## 1. Health & Public Authentication (`/api/health`, `/api/auth/**`)

> **Authentication Policy (Milestone 2):** Farmer OTP login and OTP registration endpoints (`/api/auth/farmer/send-otp`, `/api/auth/farmer/verify-otp`) have been permanently removed and return HTTP `404`. Farmers authenticate with Mobile Number + Password; Advisors and Admins authenticate with Email + Password. Pass `optional` `"loginRole": "FARMER" | "ADVISOR" | "ADMIN"` in `POST /api/auth/login` to enforce matching portal role checks.

| Method | Endpoint | Access | Purpose |
| --- | --- | --- | --- |
| `GET` | `/api/health` | Public | Application health & IST server timestamp |
| `GET` | `/v3/api-docs` | Public | Live auto-synchronized OpenAPI 3.0.3 JSON specification |
| `GET` | `/api-docs` | Public | Interactive OpenAPI endpoint explorer |
| `GET` | `/api/auth/plans` | Public | List active SaaS subscription plans |
| `POST` | `/api/auth/tenant/register` | Public | Onboard FPO / Organization tenant (14-day trial + admin user) |
| `POST` | `/api/auth/farmer/register` | Public | Register Farmer (Mobile + optional Email + Strong Password + `acceptTerms=true`) |
| `POST` | `/api/auth/advisor/register` | Public | Register Agricultural Advisor (Email + optional Mobile + Strong Password; requires email verification + admin approval) |
| `GET` | `/api/auth/verify-email` | Public | Verify advisor email token |
| `POST` | `/api/auth/login` | Public | Sign in with Mobile/Email + Password (plus optional `loginRole`) -> JWT |
| `POST` | `/api/auth/forgot-password` | Public | Request email password reset token (Advisor / Admin / email-linked accounts) |
| `POST` | `/api/auth/reset-password` | Public | Reset password with one-time token |
| `GET` | `/api/auth/me` | Authenticated | Current user profile, roles & tenant ID |

---

## 2. Farmer Core, Farms, Crops & Operations (`/api/farmer/**`, `ROLE_FARMER`)

| Method | Endpoint | Purpose |
| --- | --- | --- |
| `GET` | `/api/farmer/dashboard` | Farmer KPIs, weather, prices, cycles, recent finance & alerts |
| `GET` / `PUT` | `/api/farmer/profile` | Read or update full Farmer profile |
| `POST` | `/api/farmer/profile/password` | Self-service password change (requires current password) |
| `POST` | `/api/farmer/farms` | Create farm (enforces tenant `maxFarmsPerFarmer` quota) |
| `GET` | `/api/farmer/farms` | List farms (`?includeArchived=true|false`) |
| `GET` | `/api/farmer/farms/{farmId}` | Farm details and fields |
| `PUT` | `/api/farmer/farms/{farmId}` | Update farm details |
| `POST` | `/api/farmer/farms/{farmId}/archive` | Archive / restore farm |
| `POST` | `/api/farmer/farms/{farmId}/fields` | Add field / plot to farm |
| `GET` | `/api/farmer/crops/catalogue` | Crop guidance catalogue |
| `GET` | `/api/farmer/crops/recommendations` | Personalized crop recommendations (`?season=&soilType=&irrigationAvailable=`) |
| `GET` / `POST` | `/api/farmer/cycles` | List or start crop cycles |
| `GET` / `PUT` | `/api/farmer/cycles/{cycleId}` | View or update crop cycle status/yield |
| `POST` | `/api/farmer/cycles/{cycleId}/activities` | Log sowing/irrigation/fertilizer/harvest activity |
| `GET` | `/api/farmer/reports` | Farm & crop analytics summary |
| `GET` | `/api/farmer/operations` | Summary of labour wages, inventory stock & equipment |
| `POST` | `/api/farmer/operations/labour` | Add labour wage entry |
| `PATCH` | `/api/farmer/operations/labour/{id}/pay` | Mark labour wage as `PAID` |
| `DELETE` | `/api/farmer/operations/labour/{id}` | Delete labour record |
| `POST` | `/api/farmer/operations/inventory` | Add seed/fertilizer/pesticide stock item |
| `PATCH` | `/api/farmer/operations/inventory/{id}/adjust` | Adjust inventory quantity (`?delta=`) |
| `DELETE` | `/api/farmer/operations/inventory/{id}` | Delete inventory item |
| `POST` | `/api/farmer/operations/equipment` | Register farm equipment / machinery |
| `PATCH` | `/api/farmer/operations/equipment/{id}/maintain` | Log maintenance & next service date |
| `DELETE` | `/api/farmer/operations/equipment/{id}` | Delete equipment record |
| `POST` | `/api/farmer/queries` | Submit agricultural question to advisors |

---

## 3. Weather, Market Prices, Crop Disease AI & Schemes (`ROLE_FARMER`)

| Method | Endpoint | Purpose |
| --- | --- | --- |
| `GET` | `/api/farmer/weather` | 7-day forecast & current weather for district/GPS |
| `GET` | `/api/farmer/weather/history` | Recent historical weather observations & forecasts |
| `GET` | `/api/farmer/market-prices` | Search APMC prices (`?state=&district=&commodity=`) |
| `GET` | `/api/farmer/market-prices/compare` | Compare commodity prices across mandis |
| `GET` | `/api/farmer/market-prices/history` | Multi-day APMC price trend history (`?commodity=&state=&days=30`) |
| `GET` | `/api/farmer/market-prices/filters` | Distinct available states, districts, commodities |
| `POST` | `/api/farmer/diseases/identify` | Upload leaf image (`multipart/form-data`) for AI screening |
| `GET` | `/api/farmer/diseases` | List farmer's disease checks |
| `GET` | `/api/farmer/diseases/{recordId}` | View diagnosis details & guidance |
| `POST` | `/api/farmer/diseases/{recordId}/request-review` | Escalate case for Advisor verification |
| `GET` | `/api/farmer/diseases/{recordId}/image` | Download uploaded leaf photo |
| `GET` | `/api/farmer/diseases/catalogue` | Disease reference catalogue |
| `GET` / `POST` | `/api/farmer/schemes/profile` | Read or update eligibility profile |
| `GET` | `/api/farmer/schemes` | Search & match government schemes |
| `GET` | `/api/farmer/schemes/{schemeId}` | Scheme details & checklist |
| `GET` | `/api/farmer/schemes/applications` | Tracked scheme applications |
| `POST` | `/api/farmer/schemes/{schemeId}/application` | Save/update scheme application status |
| `GET` / `POST` | `/api/farmer/schemes/documents` | List or upload encrypted eligibility documents |
| `GET` / `DELETE` | `/api/farmer/schemes/documents/{documentId}` | Download (`/download`) or delete encrypted document |

---

## 4. Voice Assistant, Finance & Notifications (`ROLE_FARMER`)

| Method | Endpoint | Purpose |
| --- | --- | --- |
| `POST` | `/api/farmer/assistant/query` | Process multilingual voice/text command (`kn`, `en`, `hi`, `te`, `ta`) |
| `POST` | `/api/farmer/assistant/confirm` | Confirm pending voice write action (expense/activity log) |
| `GET` | `/api/farmer/finance/dashboard` | Ledger summary, P&L & crop breakdown |
| `POST` | `/api/farmer/finance` | Add expense or income transaction |
| `POST` | `/api/farmer/finance/with-receipt` | Add financial entry with AES-256 encrypted receipt upload |
| `GET` / `PUT` / `DELETE` | `/api/farmer/finance/{transactionId}` | Read, update, or delete financial transaction |
| `GET` | `/api/farmer/finance/{transactionId}/receipt` | Download decrypted receipt |
| `GET` | `/api/farmer/finance/export.csv` | Export ledger CSV |
| `GET` | `/api/farmer/finance/export.pdf` | Export ledger PDF report (`application/pdf`) |
| `GET` | `/api/farmer/notifications` | Paginated notifications |
| `GET` | `/api/farmer/notifications/unread-count` | Unread alert counter |
| `POST` | `/api/farmer/notifications/{notificationId}/read` | Mark single alert read |
| `POST` | `/api/farmer/notifications/read-all` | Mark all alerts read |
| `DELETE` | `/api/farmer/notifications/{notificationId}` | Delete alert |
| `GET` / `PUT` | `/api/farmer/notifications/preferences` | Notification channel preferences |
| `GET` / `POST` | `/api/farmer/notifications/price-alerts` | List or create commodity target price alerts |
| `POST` | `/api/farmer/notifications/price-alerts/{alertId}/toggle` | Pause/resume price alert |
| `DELETE` | `/api/farmer/notifications/price-alerts/{alertId}` | Remove price alert |

---

## 5. Advisor & Admin (`/api/advisor/**`, `/api/admin/**`)

| Method | Endpoint | Access | Purpose |
| --- | --- | --- | --- |
| `GET` | `/api/advisor/stats` | `ROLE_ADVISOR` | Open queries & answered metrics |
| `GET` / `PUT` | `/api/advisor/profile` | `ROLE_ADVISOR` | Read or update Advisor profile & availability |
| `POST` | `/api/advisor/profile/password` | `ROLE_ADVISOR` | Self-service password change |
| `GET` | `/api/advisor/queries` | `ROLE_ADVISOR` | Farmer query inbox |
| `POST` | `/api/advisor/queries/{queryId}/reply` | `ROLE_ADVISOR` | Reply & resolve farmer query |
| `GET` | `/api/advisor/diseases` | `ROLE_ADVISOR` | Paginated farmer leaf disease checks for review |
| `POST` | `/api/advisor/diseases/{recordId}/guidance` | `ROLE_ADVISOR` | Add advisor guidance to disease check |
| `GET` | `/api/advisor/disease-images/{recordId}` | `ROLE_ADVISOR` | Download farmer leaf image securely |
| `GET` / `POST` | `/api/advisor/articles` | `ROLE_ADVISOR` | List or publish agricultural articles |
| `POST` | `/api/advisor/availability` | `ROLE_ADVISOR` | Update consultation availability status |
| `GET` | `/api/advisor/farmers` | `ROLE_ADVISOR` | List assigned farmers |
| `GET` | `/api/admin/stats` | `ROLE_ADMIN` | Platform/tenant KPIs & quota summary |
| `GET` / `POST` | `/api/admin/users`, `/api/admin/users/{userId}/status` | `ROLE_ADMIN` | Manage users & account status |
| `GET` / `POST` | `/api/admin/advisors/pending`, `/{profileId}/approve|reject` | `ROLE_ADMIN` | Advisor verification approval workflow |
| `GET` | `/api/admin/audits` | `ROLE_ADMIN` | Audit trail log |
| `GET` / `POST` | `/api/admin/diseases/catalogue`, `/ai-settings` | `ROLE_ADMIN` | Disease catalogue & AI provider configuration |
| `GET` / `POST` / `PUT` | `/api/admin/tenants/usage`, `/tenants`, `/tenants/{id}/settings|status` | `ROLE_ADMIN` | Multi-tenant usage, onboarding & settings |
| `GET` / `POST` | `/api/admin/plans`, `/api/admin/subscriptions/**` | `ROLE_ADMIN` | SaaS plans, subscription assignments & lifecycle check |
| `GET` / `POST` / `PUT` | `/api/admin/schemes/**`, `/api/admin/schemes/sync` | `ROLE_ADMIN` | Government scheme management, completeness & myScheme sync |
| `GET` / `POST` | `/api/admin/crops`, `/api/admin/commodities`, `/api/admin/announcements` | `ROLE_ADMIN` | Crop catalog, commodities & announcements management |
| `POST` | `/api/admin/weather/sync` | `ROLE_ADMIN` | Trigger district weather synchronization |
| `POST` | `/api/admin/market-prices/sync` | `ROLE_ADMIN` | Trigger live APMC (`data.gov.in`) market price sync |
