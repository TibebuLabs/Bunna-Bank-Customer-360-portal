# Bunna Bank Customer 360 Portal

A demo-ready staff banking portal. The frontend is React + Vite (Tailwind), and the backend is a detailed **Spring Boot 3.5 / Java 25** service with branch-scoped role-based access control, CBS staff unlock and ERP password reset, an account-unlock workflow, full SMS lifecycle management, channel-failure alerting, and an audit trail.

The former Node/Express + Vercel serverless backend has been removed. Everything now runs against the Spring Boot API.

---

## Stack

| Layer | Technology |
| --- | --- |
| Frontend | React 18, Vite 5, Tailwind CSS, React Router, Axios |
| Backend | Spring Boot 3.5.6, Java 25 (runs on JDK 25+), Spring Web, Spring Security, Spring Data JPA |
| Auth | Stateless JWT (HS512), BCrypt password hashing |
| Demo database | H2 in-memory (`demo` profile, seeded on startup) |
| Production database | PostgreSQL (`postgres` profile) |
| Build | Maven Wrapper (no local Maven install required) |

---

## Quick start

### 1. Start the backend (`demo` profile)

```powershell
cd backend

# Point JAVA_HOME at a JDK 25+ installation (example: Eclipse Adoptium)
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-25.0.5.8-hotspot"

.\mvnw.cmd -DskipTests package
java -jar target\customer360-api-1.0.0.jar --spring.profiles.active=demo
```

Linux / macOS:

```bash
cd backend
./mvnw -DskipTests package
java -jar target/customer360-api-1.0.0.jar --spring.profiles.active=demo
```

The API starts on **http://localhost:8080**. Check it with `GET /api/health`.

### 2. Start the frontend

```bash
cd client
npm install
npm run dev
```

Open **http://localhost:5173**. Vite proxies `/api` to `http://localhost:8080`.

### 3. Sign in

Use a demo role button on the login page, or use any of these accounts:

| Username | Password | Role | Branch scope |
| --- | --- | --- | --- |
| `admin` | `Admin@123` | Super Administrator | Bank-wide |
| `manager` | `Manager@123` | Branch Manager | Main (`101`) |
| `officer` | `Officer@123` | Customer Service Officer | Main (`101`) |
| `teller` | `Teller@123` | Teller | Main (`101`) |
| `compliance` | `Compliance@123` | Compliance & Audit | Bank-wide |
| `itadmin` | `Itadmin@123` | IT Administrator | Bank-wide |
| `demo` | `demo` | Customer Service Officer | Main (`101`) |

The one-click demo buttons map to dedicated seeded accounts (`demo.supervisor`, `demo.manager`, `demo.officer`, `demo.teller`, `demo.compliance`, `demo.it`, all with password `Demo@123`).

> Branch roles are bound to **Main branch (SOL `101`)**. They only see that branch's accounts, reports, unlock requests and staff. Super Admin, Compliance and IT Admin stay bank-wide.

Demo mode seeds **20 staff accounts, 20 branches, 60 customers, 77 accounts**, 10 SMS templates, 9 base SMS messages plus alert-generated traffic (40 messages after the failure monitor runs), 9 alert rules, 12 seeded channel events plus monitor-generated alerts (16 alerts after startup), an SMS opt-out, failed transactions across every channel, 4 unlock requests, and audit events. It also seeds locked CBS users in branch `101` (for unlock demos) and branch `102` (to demonstrate cross-branch denial). All of it is in-memory and resets when the backend restarts.

For exact demo logins, seed records, feature-by-feature steps, expected results, and known review findings, see **[DEMO_TEST_GUIDE.md](DEMO_TEST_GUIDE.md)**.

---

## Demo tour

| Area | What to try |
| --- | --- |
| Customer search | Search `Tibebu`, `Tigist`, or `0911234567`. Click an account card to load transactions. |
| Reports | Live bank / district / branch summaries computed from the seeded portfolio, with balances and status breakdowns. Branch users only see their own branch. |
| Branches | Browse seeded branches. Branch users see only their own branch; only a Super Admin can register a new one. |
| Unlock CBS Users | As `manager`, unlock `cbs101.teller` or `cbs101.officer` with a User ID and remark, then reset an ERP password from the branch directory. Trying `cbs102.*` is denied. |
| Customer Accounts | Raise a customer unlock request, confirm the demo OTP, then approve or reject it from a supervisor account. |
| SMS Center | Review the delivery log and timeline, send single or bulk messages, schedule or cancel, retry failures, explore analytics and templates, and manage opt-outs. |
| Channel Alerts | Track failures across ATM, POS, mobile, online, USSD, card, API, SWIFT and agent channels. Acknowledge, escalate, resolve, resend notifications, tune rules, and simulate an event. |
| Users & Roles | Create staff, change roles (Super Admin / IT Admin), enable or disable accounts. Branch managers are limited to their own branch and to Officer/Teller roles. |
| Audit Trail | Inspect security events with actor, entity, and timestamp. |
| IT Support | Local Finacle/IT knowledge base with optional Gemini AI answers. |

---

## Role-based access

Permissions are defined once in `Role.java` and enforced on the server with Spring Security authorities. The frontend hides navigation a role cannot use, but the server is the source of truth.

| Role | Highlights | Scope |
| --- | --- | --- |
| `SUPER_ADMIN` | Every permission, including role assignment, branch management and system configuration | Bank-wide |
| `BRANCH_MANAGER` | Customer view, account unlock approval, CBS user unlock, ERP password reset, SMS send, channel alerts (view + manage), user management (Officer/Teller only), audit | Own branch |
| `OFFICER` | Customer view, account unlock request, SMS send, channel alert view | Own branch |
| `TELLER` | Customer view, account unlock request, SMS view, channel alert view | Own branch |
| `COMPLIANCE` | Customer view, account unlock approval, CBS user view, SMS view, channel alerts (view + manage), audit, report export | Bank-wide |
| `IT_ADMIN` | User and role management, CBS user unlock, ERP password reset, channel alerts (view + manage), audit, customer view, unlock view | Bank-wide |

Public registration is restricted to **Officer** or **Teller**; privileged roles require `ROLE_ASSIGN`.

### Branch scoping

- `AccessService` is the single source of truth. It compares the caller's `branchCode` with the account, branch, user or unlock request being touched.
- Customer search applies branch scope before its 50-customer result limit. Transactions, reports, branch directory, unlock requests, user administration, SMS records, channel alerts/events, and audit history are also scoped on the server.
- Head-office roles (`SUPER_ADMIN`, `COMPLIANCE`, `IT_ADMIN`) remain bank-wide. A branch role with no branch code fails closed and cannot access branch data.
- Branch staff can send SMS only to customers who have an account at their branch. SMS templates and global alert-rule changes are restricted to designated head-office roles.
- A branch manager cannot create, edit, disable or reset a user from another branch, and cannot assign privileged roles.

---

## CBS user unlock and ERP password reset

The **Unlock CBS Users** page has two parts:

1. **Unlock form** - enter the staff `User ID` and optional `Remarks`, then press the green **UnLock** button. The red **Clear** button resets the form.
2. **Branch CBS directory** - lists the CBS users visible to the caller with status, role, branch and last login. Locked users can be unlocked; active users can be locked; any visible user can have their ERP password reset.

`POST /api/cbs-users/unlock` sets the staff account back to active. `POST /api/cbs-users/{id}/reset-password` generates a temporary password, stores only its BCrypt hash, shows the password once in the UI, and records an `ERP_PASSWORD_RESET` audit event. Seeded locked users include `cbs101.officer`, `cbs101.teller`, `cbs102.officer` and `cbs102.teller`.

---

## Customer account unlock workflow

1. An Officer/Teller creates a request with `POST /api/unlock/requests`.
2. The API generates a 6-digit code (valid 10 minutes) and returns a `referenceCode` and `requestId`. In demo mode it also returns `demoOtp` so the flow can be shown without an SMS gateway.
3. The user confirms the code with `POST /api/unlock/requests/{id}/verify`; the request moves to `PENDING_APPROVAL`.
4. A Manager/Compliance/Super Admin calls `POST /api/unlock/requests/{id}/approve` (or `/reject`).
5. Approving an `UNLOCK` request reactivates a non-active account.

Every request stores its `branchCode`. Branch managers only see, verify, approve or reject requests for their own branch. Every step is written to the audit trail.

---

## SMS management

The SMS subsystem covers the whole message lifecycle, not just a send button.

**Sending**
- Templates support English and Amharic bodies and are seeded with transaction, OTP, unlock, branch-notice, failed-transaction and fraud examples.
- `POST /api/sms/send` sends one message; `POST /api/sms/bulk` accepts up to 1,000 recipients, de-duplicates phones, validates them, and skips opted-out recipients. Branch staff may only message phone numbers linked to customers in their branch; message history and opt-out views are similarly scoped.
- Each message stores segments (160 chars each), estimated cost, priority (LOW/NORMAL/HIGH/CRITICAL), category, language, and optional related entity.
- Supplying `scheduledAt` in the future stores the message as `SCHEDULED`; the scheduler dispatches it when due.

**Delivery states**
`QUEUED → SCHEDULED → SENT → DELIVERED`, plus `FAILED`, `RETRYING`, `CANCELLED`, and `BLOCKED`. Every transition is written as an `SmsEvent`, giving each message a full timeline (`CREATED`, `QUEUED`, `DISPATCHED`, `SENT`, `DELIVERED`, `CALLBACK_RECEIVED`, `RETRY_SCHEDULED`, `OPT_OUT`, …).

**Operations**
- The background scheduler dispatches due scheduled/retrying messages every 30 seconds.
- Failed provider callbacks automatically move a message to `RETRYING` until `maxAttempts`; staff can also retry or cancel manually.
- `POST /api/sms/callback` is the gateway delivery-receipt webhook (token `X-Sms-Token`). It marks messages delivered or failed.
- `GET /api/sms/analytics` returns status/category/failure breakdowns, 7-day volume, provider performance, delivery rate, and estimated spend.
- `POST /api/sms/inbound` is the gateway webhook for customer replies (token `X-Inbound-Token`). It handles `BAL` (masked balances), `STOP` (opt out), `START`/`UNSTOP` (opt in), and `HELP`.
- Opted-out phones are blocked from alert, transaction and marketing SMS but still receive OTP and service replies. Staff can re-enable a number from the console.

> **Production boundary:** the current SMS dispatcher is a demo simulator, not a connection to a real SMS gateway. Do not treat `SENT`/`DELIVERED` in this demo as proof of provider delivery. A bank-approved provider adapter, credentials, delivery callback contract, and operational controls are required before production SMS.

---

## Channel failure alerts and notifications

Every bank channel (ATM switch, POS, mobile app, internet banking, USSD, card management, API gateway, SWIFT, agent banking, core banking) can feed the same pipeline:

```
channel event → enrichment → rule matching → dedupe/cooldown → alert → customer SMS + operations SMS
```

1. **Ingest** — a channel posts to `POST /api/alerts/webhook/channel` with header `X-Channel-Token`. Staff can replay/simulate an event through `POST /api/alerts/ingest`.
2. **Enrich** — the service resolves the account, customer, phone, branch and amount from core banking data; unknown references are still recorded.
3. **Severity** — derived from event type, error code (fraud/timeout/down) and amount bands (ETB 5k / 25k / 100k), then raised to at least the rule's severity.
4. **Rule matching** — active rules are evaluated in priority order. A rule can constrain channel, event type, amount range and an error-code regex. The first match wins; a catch-all fallback rule prevents silent drops.
5. **Deduplication** — repeat events are ignored by dedupe key/txn ref, and a per-account/rule/event cooldown suppresses alert storms.
6. **Notification** — the customer receives a templated failure/fraud SMS and operations receives a severity-tagged alert SMS. Both SMS IDs are stored on the alert for tracing.
7. **Lifecycle** — staff acknowledge, escalate (re-notifies operations), resolve with a note, or resend notifications. Every action is audited.
8. **Safety net** — `TransactionFailureMonitor` scans failed core-banking transactions and converts any that never called the webhook into channel events, idempotently by transaction reference.

Seeded rules include fraud-critical, system-error ops-only, SWIFT high-value, high-value failure, mobile timeout, API provider error, ATM failure, card auth failure, and a default catch-all. Alerts are visible in the **Channel Alerts** console with live stats, raw event log, rule management, and event simulation.

---

## API reference

All routes are under `/api`. Protected routes expect `Authorization: Bearer <token>`.

### Auth
| Method | Path | Notes |
| --- | --- | --- |
| `POST` | `/auth/login` | `{ username, password }` → `{ message, token, user }` |
| `POST` | `/auth/demo-login` | `{ role }` → same shape (demo profile only) |
| `POST` | `/auth/register` | Officer/Teller only |
| `GET` | `/auth/me` | Current user + permissions |
| `POST` | `/auth/change-password` | `{ currentPassword, newPassword }` |
| `POST` | `/auth/logout` | Client-side token disposal |
| `GET` | `/auth/demo-roles` | Available demo roles |

### Customers
| Method | Path |
| --- | --- |
| `GET` | `/customers/search?q=` |
| `GET` | `/customers/transactions?accountNo=` |
| `GET` | `/customers/{accountNo}` |

Customer and transaction DTOs intentionally use Oracle/Finacle uppercase keys (`FORACID`, `CUST_ID`, `ACCT_NAME`, `CLRBAL`, `TXN_TYPE`, …) so the existing React components work unchanged.

### Branches
| Method | Path |
| --- | --- |
| `GET` | `/branches` |
| `POST` | `/branches` (`branch:manage`) |

### Reports
| Method | Path |
| --- | --- |
| `GET` | `/reports/summary` (`report:view`) |

The summary is computed from the live account data and scoped to the caller's branch where applicable. It returns bank totals, a district breakdown, and a per-branch breakdown with balances.


### Customer account unlock
| Method | Path |
| --- | --- |
| `GET` | `/unlock/requests?status=` |
| `GET` | `/unlock/stats` |
| `POST` | `/unlock/requests` |
| `POST` | `/unlock/requests/{id}/verify` |
| `POST` | `/unlock/requests/{id}/approve` |
| `POST` | `/unlock/requests/{id}/reject` |

### CBS users and ERP passwords
| Method | Path | Notes |
| --- | --- | --- |
| `GET` | `/cbs-users?status=&query=` | Branch-scoped CBS directory (`cbs:user:view`) |
| `GET` | `/cbs-users/stats` | Total / active / locked for the caller's scope |
| `POST` | `/cbs-users/unlock` | `{ userId, remarks }` (`cbs:user:manage`) |
| `POST` | `/cbs-users/{id}/unlock` | Unlock from the directory |
| `POST` | `/cbs-users/{id}/lock` | Lock a CBS user |
| `POST` | `/cbs-users/{id}/reset-password` | Returns a one-time temporary ERP password (`erp:password:reset`) |

### SMS
| Method | Path | Notes |
| --- | --- | --- |
| `GET` | `/sms/templates` | `sms:view` |
| `POST` | `/sms/templates` | `sms:template:manage` |
| `GET` | `/sms/messages?status=&category=&q=&from=&to=&limit=` | Filtered message log |
| `GET` | `/sms/messages/{id}` | Message + lifecycle timeline |
| `GET` | `/sms/messages/phone/{phone}` | Recent messages for a phone |
| `POST` | `/sms/send` | Single send/schedule |
| `POST` | `/sms/bulk` | Bulk batch (max 1,000) |
| `POST` | `/sms/messages/{id}/retry` | Manual retry |
| `POST` | `/sms/messages/{id}/cancel` | Cancel scheduled/queued |
| `GET` | `/sms/stats` | Counts, delivery rate, cost |
| `GET` | `/sms/analytics` | Breakdowns, 7-day volume, providers |
| `GET` | `/sms/opt-outs` | Opt-out list |
| `POST` | `/sms/opt-outs/{phone}/restore` | Re-enable a number |
| `POST` | `/sms/callback` | Gateway receipt (`X-Sms-Token`) |
| `POST` | `/sms/inbound` | Inbound reply (`X-Inbound-Token`) |

### Channel alerts
| Method | Path | Notes |
| --- | --- | --- |
| `GET` | `/alerts?status=&severity=&channel=&eventType=&q=` | Alert list (`alert:view`) |
| `GET` | `/alerts/stats` | Live alert statistics |
| `GET` | `/alerts/{id}` | Alert detail |
| `POST` | `/alerts/{id}/acknowledge` | `alert:manage` |
| `POST` | `/alerts/{id}/escalate` | Re-notifies operations |
| `POST` | `/alerts/{id}/resolve` | Resolution note |
| `POST` | `/alerts/{id}/notify?customer=&operations=` | Resend notifications |
| `GET` | `/alerts/events?...` | Raw channel event log |
| `GET` | `/alerts/rules` | Rules in priority order |
| `POST` | `/alerts/rules` | `alert:rule:manage`; global configuration |
| `PUT` | `/alerts/rules/{id}` | `alert:rule:manage`; global configuration |
| `PATCH` | `/alerts/rules/{id}/toggle?active=` | `alert:rule:manage`; global configuration |
| `POST` | `/alerts/ingest` | Staff simulation (`alert:manage`) |
| `POST` | `/alerts/webhook/channel` | Channel webhook (`X-Channel-Token`) |

Webhook tokens in demo mode: SMS callback `demo-callback-token`, inbound `demo-inbound-token`, channel alert `demo-channel-token`.

### Users, audit, health
| Method | Path | Notes |
| --- | --- | --- |
| `GET` | `/users` | Branch managers only receive their own branch |
| `POST` | `/users` | Branch managers can only create Officer/Teller users in their branch |
| `PUT` | `/users/{id}/role` | Target must be in the caller's scope |
| `PUT` | `/users/{id}/status` | Target must be in the caller's scope |
| `GET` | `/audit/logs` | `audit:view` |
| `GET` | `/health` | Public |

---

## Configuration

The default Spring profile is `postgres`, intended for the Supabase PostgreSQL connection configured through environment variables. Demo mode is opt-in: use `SPRING_PROFILES_ACTIVE=demo` only for a local seeded H2 demo. The PostgreSQL profile fails closed when database credentials are missing and validates, but does not create or migrate, the schema.

| Variable | Default | Purpose |
| --- | --- | --- |
| `SERVER_PORT` | `8080` | API port |
| `JWT_SECRET` | Required outside the demo profile | Signing key; keep in a secret manager |
| `JWT_EXPIRATION_MINUTES` | `480` | Token lifetime |
| `DATABASE_URL` | Required | PostgreSQL JDBC URL; use the Supabase transaction pooler URL |
| `DB_USER` | Required | PostgreSQL username; Supabase pooler users usually include the project ref |
| `DB_PASSWORD` | Required | Supabase database password |
| `DDL_AUTO` | `validate` | Hibernate schema mode; keep as `validate` for production |
| `DEMO_MODE` | `false` | Enables demo-login and demo OTP echo |
| `SEED_DATA` | `false` | Seeds demo users/customers/etc. |
| `CORS_ORIGINS` | `http://localhost:5173,http://localhost:3000` | Allowed browser origins |
| `VITE_API_URL` | `/api` | Frontend API base URL; use only same-origin or an explicitly trusted API origin |
| `SMS_COST` | `0.35` | Cost per SMS segment |
| `SMS_INBOUND_TOKEN` | Required | Inbound webhook token |
| `SMS_CALLBACK_TOKEN` | Required | Delivery-receipt webhook token |
| `SMS_PROVIDER` | Required | Provider label; a real gateway adapter is not yet implemented |
| `SMS_MAX_ATTEMPTS` | `3` | Automatic retry limit |
| `SMS_RETRY_DELAY_MINUTES` | `2` | Delay between retries |
| `SMS_AUTO_DELIVER` | `false` | Demo profile only; never use simulated receipts in production |
| `SMS_DISPATCH_INTERVAL_MS` | `30000` | Scheduler dispatch interval |
| `ALERT_WEBHOOK_TOKEN` | Required | Channel alert webhook token |
| `ALERT_OPERATIONS_PHONE` | `0911000001` | Default operations alert recipient |
| `ALERT_MONITOR_ENABLED` | `true` | Convert failed transactions to alerts |
| `ALERT_MONITOR_INTERVAL_MS` | `60000` | Failure monitor interval |

### PostgreSQL profile

The backend does not automatically load `.env` files. Copy `.env.example` to the
root `.env`, replace every placeholder with your Supabase connection settings and
locally generated secrets, then run `.\backend\run.ps1` from the repository root.
The script loads the root `.env`, rejects unconfigured placeholders, and starts
Spring Boot with the default PostgreSQL profile. Never commit real credentials;
`.env` is ignored by Git.

For an optional local PostgreSQL instance instead of Supabase, start the Compose
database and set `DATABASE_URL=jdbc:postgresql://localhost:5432/bunna_bank`,
`DB_USER=postgres`, and `DB_PASSWORD` to the same value as `POSTGRES_PASSWORD`.
The Supabase pooler values are the default examples in `.env.example`; do not use
them when connecting to the local Compose database.

```powershell
docker compose up -d postgres
```

PostgreSQL is the default Spring profile, so no explicit profile flag is required.
`SPRING_PROFILES_ACTIVE=postgres` may be set explicitly if desired.

```bash
SPRING_PROFILES_ACTIVE=postgres \
JWT_SECRET=<strong-random-secret-from-secret-manager> \
DATABASE_URL=jdbc:postgresql://localhost:5432/bunna_bank \
DB_USER=postgres \
DB_PASSWORD=<secret-from-secret-manager> \
SMS_INBOUND_TOKEN=<secret> \
SMS_CALLBACK_TOKEN=<secret> \
SMS_PROVIDER=<approved-provider> \
ALERT_WEBHOOK_TOKEN=<secret> \
DDL_AUTO=validate \
DEMO_MODE=false \
SEED_DATA=false \
java -jar target/customer360-api-1.0.0.jar
```

Apply [V1__branch_scope.sql](backend/src/main/resources/db/manual/V1__branch_scope.sql) through the bank's approved database-change process before starting the PostgreSQL profile. `DDL_AUTO=validate` prevents Hibernate from silently modifying production schema.

#### Supabase

Keep Supabase credentials on the backend. Do not add a database password, pooler URL, or Supabase service-role key to the Vite client or any `VITE_*` variable. The Spring API uses JDBC, so convert the Supabase transaction-pooler URI to a JDBC URL and pass its username and password separately. Replace the host, project ref, and password with the values from your Supabase project's connection settings:

```powershell
$env:DATABASE_URL = "jdbc:postgresql://YOUR_POOLER_HOST:6543/postgres?sslmode=require"
$env:DB_USER = "postgres.YOUR_PROJECT_REF"
$env:DB_PASSWORD = "<your Supabase database password>"
$env:JWT_SECRET = "<strong random secret>"
$env:PG_PREPARE_THRESHOLD = "0"
$env:DEMO_MODE = "false"
$env:SEED_DATA = "false"
# Also set SMS_INBOUND_TOKEN, SMS_CALLBACK_TOKEN, SMS_PROVIDER, and ALERT_WEBHOOK_TOKEN.
.\mvnw.cmd spring-boot:run
```

Port `6543` is the shared transaction-mode pooler for application traffic. The PostgreSQL profile disables JDBC server-side prepared statements by default (`PG_PREPARE_THRESHOLD=0`) for compatibility with transaction pooling. Do not append the URI-only `pgbouncer=true` option to the JDBC URL. The supplied session-mode URI on port `5432` (`DIRECT_URL`) is for migration tooling, not the running API; this backend does not consume `DIRECT_URL` or run migrations automatically. Apply the required schema changes, including `V1__branch_scope.sql`, with the session-mode connection before deploying. Keep `DDL_AUTO=validate`; an empty Supabase database must be initialized with the application's approved schema migrations before the API can start.

### H2 console (demo)

While the demo profile runs, open **http://localhost:8080/h2-console** with JDBC URL `jdbc:h2:mem:bunna`, user `sa`, and an empty password.

---

## Project structure

```
.
├── backend/                      ← Spring Boot API
│   ├── .mvn/                     ← Maven wrapper
│   ├── mvnw / mvnw.cmd
│   ├── pom.xml
│   └── src/main/java/et/bunnabank/customer360/
│       ├── config/               ← Security, CORS, data seeding
│       ├── controller/           ← REST controllers
│       ├── domain/               ← JPA entities, Role, Permission
│       ├── dto/                  ← Request/response records
│       ├── exception/            ← API error handling
│       ├── repository/           ← Spring Data repositories
│       ├── scheduler/            ← SMS dispatcher, transaction failure monitor
│       ├── security/             ← JWT service, access checks
│       └── service/              ← Business logic (SMS, alerts, unlock, reports)
├── client/                       ← React + Vite frontend
│   ├── src/pages/                ← Login, Dashboard, Unlock, Sms, ChannelAlerts, Users, Audit, …
│   ├── src/components/           ← Shared UI
│   └── vite.config.mjs           ← `/api` proxy → :8080
└── README.md
```

---

## Build and verify

```powershell
# Backend
cd backend
.\mvnw.cmd -DskipTests package

# Frontend production build
cd ..\client
npm run build
```

Demo data is held in memory and is re-seeded every time the backend restarts with the `demo` profile.

### Security notes

- Change `JWT_SECRET` before any real deployment.
- Demo OTPs are only returned when `DEMO_MODE=true`.
- The H2 console and demo login are intended for local demos only.
