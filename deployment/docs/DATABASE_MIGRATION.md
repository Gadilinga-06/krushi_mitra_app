# Krushi Mitra — Database Compatibility & Migration Audit (`V1`–`V11`)

## 1. Executive Summary

- **Schema Authority:** Flyway (`classpath:db/migration`, versions `V1` through `V11`).
- **JPA Validation Mode:** `spring.jpa.hibernate.ddl-auto=validate` (`spring.jpa.open-in-view=false`).
- **Java Data Access Layer:** Pure Spring Data JPA + JPQL across all repositories. **Zero** native SQL queries (`nativeQuery = true`, `createNativeQuery`, or `JdbcTemplate`) exist in `src/main/java`.
- **V1–V11 Integrity:** `V1`–`V11` were **NOT rewritten or altered**, preserving local development and migration checksums. No `V12` migration was needed because all required tenant/analytics indexes already exist in `V1`–`V11`.

## 2. TiDB Cloud Starter Compatibility Audit Findings

While TiDB implements the MySQL 8.0 wire protocol and passes all JPQL queries used by Krushi Mitra, **three concrete MySQL-vs-TiDB compatibility risks** were identified in Flyway execution and `V4`/`V5`/`V7`/`V8`/`V9` DDL statements:

### Finding 1 (HIGH): Flyway Advisory Locking (`GET_LOCK` / `RELEASE_LOCK`)
- **Evidence:** Spring Boot 4.2.0 bundles `flyway-mysql` `12.11.0`. Inspection of `org.flywaydb.database.mysql.MySQLConnection.canUseNamedLockTemplate()` and `MySQLNamedLockTemplate` confirms Flyway calls `SELECT GET_LOCK(?, 10)` and `SELECT RELEASE_LOCK(?)` during migration.
- **TiDB Behavior:** TiDB treats `GET_LOCK` and `RELEASE_LOCK` as noop functions, which raise an error unless `tidb_enable_noop_functions = ON` is enabled.
- **Mitigation:**
  - Set `DB_EXTRA_PARAMS=&sessionVariables=tidb_enable_noop_functions=ON` in `/etc/krushimitra/krushimitra.env`, OR execute `SET GLOBAL tidb_enable_noop_functions = ON;` as the cluster admin before running Flyway.
  - Note: Only run **one** application instance during startup migrations when `GET_LOCK` is a noop.

### Finding 2 (HIGH): Multi-Clause `ALTER TABLE` Referencing Newly Added Columns (`V4`, `V5`, `V7`, `V8`, `V9`)
TiDB executes multi-clause `ALTER TABLE` statements left-to-right and can reject statements that combine `ADD COLUMN` with subsequent `AFTER <newly_added_col>`, `ADD CONSTRAINT UNIQUE (<newly_added_col>)`, or `ADD CONSTRAINT FOREIGN KEY (<newly_added_col>)` in the same `ALTER TABLE`:

| Migration | Affected Statement(s) | Reason |
|---|---|---|
| **V4** | `ALTER TABLE advisor_profiles ADD COLUMN available_for_consultation ... AFTER approval_status, ADD COLUMN availability_note ... AFTER available_for_consultation;` | `AFTER` references column added in same `ALTER TABLE`. |
| **V5** | `ALTER TABLE farms ...`, `fields ...`, `crops ...`, `crop_cycles ...`, `crop_activities ...` | Multiple `ADD COLUMN ... AFTER <col_added_in_same_alter>` clauses. |
| **V7** | `ALTER TABLE disease_records ADD COLUMN farm_id ..., ADD COLUMN field_id ..., ADD COLUMN assigned_advisor_id ..., ADD CONSTRAINT fk_disease_records_farm FOREIGN KEY (farm_id) ..., ADD CONSTRAINT fk_disease_records_field FOREIGN KEY (field_id) ..., ADD CONSTRAINT fk_disease_records_assigned_advisor FOREIGN KEY (assigned_advisor_id) ...;` | Combines `ADD COLUMN` + `ADD CONSTRAINT FOREIGN KEY` on the newly added columns in one `ALTER TABLE`. |
| **V8** | `ALTER TABLE government_schemes ADD COLUMN scheme_code ..., ..., ADD CONSTRAINT uk_gov_schemes_code UNIQUE (scheme_code);` | Combines `ADD COLUMN` + `ADD CONSTRAINT UNIQUE` on `scheme_code` in one `ALTER TABLE`. |
| **V9** | `ALTER TABLE farmer_expenses ADD COLUMN field_id ..., ..., ADD CONSTRAINT fk_farmer_expenses_field FOREIGN KEY (field_id) REFERENCES fields(id) ON DELETE SET NULL;` | Combines `ADD COLUMN` + `ADD CONSTRAINT FOREIGN KEY (field_id)` in one `ALTER TABLE`. |

**TiDB-Safe Workaround (without rewriting `V1`–`V11`):**
1. Test `V1`–`V11` on a fresh TiDB Cloud Starter staging database first (`flyway:migrate` or dry-run startup).
2. If TiDB rejects any multi-clause `ALTER TABLE` in `V4`/`V5`/`V7`/`V8`/`V9`:
   - Apply the schema using single-statement `ALTER TABLE` steps (one `ADD COLUMN` per statement, followed by separate `ADD CONSTRAINT` statements) via `mysql` CLI,
   - Verify all tables/constraints match `V1`–`V11`,
   - Run Flyway baseline (`FLYWAY_BASELINE_ON_MIGRATE=true`, `spring.flyway.baseline-version=11`) so Flyway marks `V11` as applied and validates Hibernate entities via `ddl-auto=validate`.

### Finding 3 (MEDIUM): TiDB Connection Idle Timeout & Foreign Key Index Rules
- **Evidence:** TiDB Cloud Starter terminates idle public TCP connections after **340 seconds**.
- **Mitigation:** `application-production.properties` sets `hikari.idle-timeout=240000` (4 min), `hikari.max-lifetime=300000` (5 min), and `hikari.keepalive-time=120000` (2 min).
- **Foreign Keys:** All foreign keys in `V1`–`V11` reference `PRIMARY KEY` (`id`) columns, which are indexed on every parent table, satisfying TiDB's parent-index requirement.
- **JSON Column:** `tenants.settings_json` uses `JSON NULL` in `V1` and `@Column(name = "settings_json", columnDefinition = "json")` in `Tenant.java`, supported by TiDB v5.0+.

## 3. Recommended Compatible Actual MySQL Alternative (₹0/month)

If TiDB Cloud Starter rejects `V7`/`V8`/`V9` multi-clause `ALTER TABLE` statements or if you approach the 50M RU/month quota, the recommended **100% MySQL-compatible ₹0/month alternative** is:
- **Self-managed MySQL 8.4 LTS** running on the same Oracle Cloud Always Free **Ampere A1 (2 OCPU / 12 GB RAM)** VM, bound strictly to `127.0.0.1:3306` (`bind-address = 127.0.0.1`).
  - Why: 100% native MySQL 8.4 behavior for `V1`–`V11`, `GET_LOCK`/`RELEASE_LOCK`, `ALTER TABLE`, and `mysqldump`; zero RU limits; zero network latency.
  - Tradeoff: Shares VM RAM/disk (~500 MB–1 GB InnoDB buffer pool) with the JVM and requires regular execution of `backup.sh` with offsite `rclone` sync because there is no managed DB provider snapshot.

## 4. Migration & Validation Procedure

1. Verify `mysql` client TLS connection to TiDB Cloud Starter:
   ```bash
   mysql --host="$DB_HOST" --port=4000 --user="$DB_USERNAME" --ssl-mode=VERIFY_IDENTITY -p -e "SELECT VERSION();"
   ```
2. Ensure database exists:
   ```sql
   CREATE DATABASE IF NOT EXISTS krushi_mitra CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```
3. Start application once with `SPRING_PROFILES_ACTIVE=production`. Flyway runs `V1`–`V11`, then Hibernate validates every entity against the live schema (`spring.jpa.hibernate.ddl-auto=validate`).
4. Verify `flyway_schema_history` shows `V1` through `V11` with `success = 1`.
