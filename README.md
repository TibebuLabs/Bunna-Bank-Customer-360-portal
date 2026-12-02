# Bunna Bank Customer 360 Portal

A demo-ready staff banking portal. The frontend is React + Vite (Tailwind), and the backend is a detailed **Spring Boot 3.5 / Java 21** service with role-based access control, an account-unlock workflow, SMS management, and an audit trail.

The former Node/Express + Vercel serverless backend has been removed. Everything now runs against the Spring Boot API.

---

## Stack

| Layer | Technology |
| --- | --- |
| Frontend | React 18, Vite 5, Tailwind CSS, React Router, Axios |
| Backend | Spring Boot 3.5.6, Java 21 (runs on JDK 21+), Spring Web, Spring Security, Spring Data JPA |
| Auth | Stateless JWT (HS512), BCrypt password hashing |
| Demo database | H2 in-memory (`demo` profile, seeded on startup) |
| Production database | PostgreSQL (`postgres` profile) |
| Build | Maven Wrapper (no local Maven install required) |

---

## Quick start

### 1. Start the backend (`demo` profile)

```powershell
cd backend

# Point JAVA_HOME at a JDK 21+ installation (example: Eclipse Adoptium)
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

| Username | Password | Role |
| --- | --- | --- |
| `admin` | `Admin@123` | Super Administrator |
| `manager` | `Manager@123` | Branch Manager |
| `officer` | `Officer@123` | Customer Service Officer |
| `teller` | `Teller@123` | Teller |
| `compliance` | `Compliance@123` | Compliance & Audit |
| `itadmin` | `Itadmin@123` | IT Administrator |
| `demo` | `demo` | Customer Service Officer |

The one-click demo buttons map to dedicated seeded accounts (`demo.supervisor`, `demo.manager`, `demo.officer`, `demo.teller`, `demo.compliance`, `demo.it`, all with password `Demo@123`).

> Demo accounts are **bank-wide** (`branchCode = null`) so every role can search all seeded customers.

Demo mode seeds **13 staff accounts, 20 branches, 60 customers, 77 accounts**, 5 SMS templates, unlock requests, SMS messages, and audit events. All of it is in-memory and resets when the backend restarts.

---

## Demo tour

| Area | What to try |
| --- | --- |
| Customer search | Search `Tibebu`, `Tigist`, or `0911234567`. Click an account card to load transactions. |
| Reports | Live bank / district / branch summaries computed from the seeded portfolio, with balances and status breakdowns. |
| Branches | Browse the 20 seeded branches. Managers can register a new branch. |
| Account Unlock | Raise a request, confirm the demo OTP, then approve or reject it from a supervisor account. |
| SMS Center | Review the delivery log, send an SMS, inspect templates, and create a template. |
| Users & Roles | Create staff, change roles (Super Admin / IT Admin), enable or disable accounts. |
| Audit Trail | Inspect security events with actor, entity, and timestamp. |
| IT Support | Local Finacle/IT knowledge base with optional Gemini AI answers. |

---

## Role-based access

Permissions are defined once in `Role.java` and enforced on the server with Spring Security authorities. The frontend hides navigation a role cannot use, but the server is the source of truth.

| Role | Highlights |
| --- | --- |
| `SUPER_ADMIN` | Every permission, including role assignment and system configuration |
| `BRANCH_MANAGER` | Customer view, unlock approval, SMS send, user management (Officer/Teller only), audit, branch management |
| `OFFICER` | Customer view, unlock request, SMS send |
| `TELLER` | Customer view, unlock request, SMS view |
| `COMPLIANCE` | Customer view, unlock approval, SMS view, audit, report export |
| `IT_ADMIN` | User and role management, audit, customer view, unlock view |

Public registration is restricted to **Officer** or **Teller**; privileged roles require `ROLE_ASSIGN`.

---

## Account unlock workflow

1. An Officer/Teller creates a request with `POST /api/unlock/requests`.
2. The API generates a 6-digit code (valid 10 minutes) and returns a `referenceCode` and `requestId`. In demo mode it also returns `demoOtp` so the flow can be shown without an SMS gateway.
3. The user confirms the code with `POST /api/unlock/requests/{id}/verify`; the request moves to `PENDING_APPROVAL`.
4. A Manager/Compliance/Super Admin calls `POST /api/unlock/requests/{id}/approve` (or `/reject`).
5. Approving an `UNLOCK` request reactivates a non-active account.

Every step is written to the audit trail.

---

## SMS management

- Templates support English and Amharic bodies and are seeded with transaction, OTP, unlock, and branch-notice examples.
- Sending calculates segments (160 chars each) and estimated cost, then records the message in the delivery log.
- `POST /api/sms/inbound` is a gateway webhook authenticated with `X-Inbound-Token`. It answers `BAL`, `STOP`, and `HELP` commands.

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


### Account unlock
| Method | Path |
| --- | --- |
| `GET` | `/unlock/requests?status=` |
| `GET` | `/unlock/stats` |
| `POST` | `/unlock/requests` |
| `POST` | `/unlock/requests/{id}/verify` |
| `POST` | `/unlock/requests/{id}/approve` |
| `POST` | `/unlock/requests/{id}/reject` |

### SMS
| Method | Path |
| --- | --- |
| `GET` | `/sms/templates` |
| `POST` | `/sms/templates` |
| `GET` | `/sms/messages` |
| `GET` | `/sms/messages/{phone}` |
| `POST` | `/sms/send` |
| `GET` | `/sms/stats` |
| `POST` | `/sms/inbound` (webhook token) |

### Users, audit, health
| Method | Path |
| --- | --- |
| `GET` | `/users` |
| `POST` | `/users` |
| `PUT` | `/users/{id}/role` |
| `PUT` | `/users/{id}/status` |
| `GET` | `/audit/logs` |
| `GET` | `/health` |

---

## Configuration

`application.yml` defaults are overridable with environment variables:

| Variable | Default | Purpose |
| --- | --- | --- |
| `SERVER_PORT` | `8080` | API port |
| `JWT_SECRET` | demo value | **Override in production** |
| `JWT_EXPIRATION_MINUTES` | `480` | Token lifetime |
| `DEMO_MODE` | `true` | Enables demo-login and demo OTP echo |
| `SEED_DATA` | `true` | Seeds demo users/customers/etc. |
| `CORS_ORIGINS` | `http://localhost:5173,http://localhost:3000` | Allowed browser origins |
| `SMS_COST` | `0.35` | Cost per SMS segment |
| `SMS_INBOUND_TOKEN` | `demo-inbound-token` | Inbound webhook token |

### PostgreSQL profile

```bash
SPRING_PROFILES_ACTIVE=postgres \
DATABASE_URL=jdbc:postgresql://localhost:5432/bunna_bank \
DB_USER=postgres \
DB_PASSWORD=postgres \
DDL_AUTO=update \
DEMO_MODE=false \
SEED_DATA=false \
java -jar target/customer360-api-1.0.0.jar
```

By default the `postgres` profile does **not** seed demo data and disables demo login.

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
│       ├── security/             ← JWT service, access checks
│       └── service/              ← Business logic
├── client/                       ← React + Vite frontend
│   ├── src/pages/                ← Login, Dashboard, Unlock, Sms, Users, Audit, …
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
