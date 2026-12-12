# Bunna Bank Customer 360 - Supabase + Spring Boot Integration Guide

## 🎯 Overview

This guide explains how to configure the Bunna Bank Customer 360 portal to work with:
1. **Mock Mode** (VITE_MOCK=true) - Frontend-only testing without backend
2. **Supabase Mode** (VITE_SUPABASE=true) - PostgreSQL backend via Supabase REST API
3. **Spring Boot Mode** (default) - Java backend on port 8080

The system automatically detects the active mode and serves appropriate data.

---

## 📦 Phase 1: Prerequisites

### 1.1 Node.js + npm
- Node.js v20+ recommended
- npm v10+ or yarn v1.10+

### 1.2 Supabase Account (for Supabase mode)
- Create account at https://supabase.io
- Create new project: `bunna-bank-360`
- Note the project URL and anon key

### 1.3 Spring Boot Backend (for Spring Boot mode)
- Java 17+ JDK
- Spring Boot 3.2+
- Maven or Gradle

---

## 🛠️ Phase 2: Environment Configuration

### 2.1 Create `.env` file in client directory

```powershell
# In the client/ directory PowerShell
set VITE_MOCK=false
set VITE_SUPABASE=false
# To enable mock mode:
# set VITE_MOCK=true
# To enable Supabase mode:
# set VITE_SUPABASE=true
```

**Important:** These environment variables are read at runtime by Vite.

### 2.2 Multiple Mode Combinations

| Mode | VITE_MOCK | VITE_SUPABASE | Behavior |
|------|-----------|---------------|----------|
| Mock Only | `true` | `false` | Local JSON data only (frontend testing) |
| Supabase | `false` | `true` | Connect to Supabase PostgreSQL |
| Spring Boot | `false` | `false` | Connect to backend on `/api` (port 8080) |
| Mock + Supabase | `true` | `true` | Mock takes precedence (development fallback) |

---

## 🐘 Phase 3: Supabase Integration

### 3.1 Create Supabase Tables

Run these SQL commands in the Supabase SQL Editor:

```sql
-- Enable UUID extension
create extension if not exists "uuid-ossp";

-- 1. users table (matches mock data structure)
create table if not exists public.users (
  id uuid default uuid_generate_v4() primary key,
  username varchar(50) unique not null,
  full_name varchar(100) not null,
  role varchar(20) not null,
  branch_code varchar(10),
  is_active boolean default true,
  created_at timestamp default now(),
  updated_at timestamp default now()
);

-- 2. accounts table (Finacle-compatible fields)
create table if not exists public.accounts (
  id uuid default uuid_generate_v4() primary key,
  foracid varchar(20) unique not null, -- Account Number
  cust_id varchar(20) not null,       -- Customer ID
  acct_name varchar(100) not null,    -- Customer Name
  schm_type varchar(10) not null,     -- Scheme Type (SBA, CAA, TDA)
  curr_code varchar(3) default 'ETB', -- Currency
  clr_bal numeric(15,2) default 0,    -- Clear Balance
  lien_amt numeric(15,2) default 0,   -- Lien Amount
  branch_code varchar(10) not null,   -- Branch SOL ID
  account_status varchar(1) default 'A', -- A=Active, D=Dormant, F=Frozen, C=Closed
  created_at timestamp default now()
);

-- 3. sms_messages table
create table if not exists public.sms_messages (
  id uuid default uuid_generate_v4() primary key,
  code varchar(20) not null,          -- TXN_DEBIT, TXN_CREDIT, OTP, etc.
  name varchar(100) not null,
  category varchar(20) not null,      -- TRANSACTION, OTP, MARKETING
  body text not null,
  status varchar(20) default 'DELIVERED', -- DELIVERED, FAILED, BLOCKED, RETRYING, SCHEDULED
  failure_code varchar(50),
  scheduled_for timestamp,
  created_at timestamp default now()
);

-- 4. channel_alerts table
create table if not exists public.channel_alerts (
  id uuid default uuid_generate_v4() primary key,
  reference varchar(20) not null,      -- EVT-000001 format
  account_no varchar(20) not null,
  customer_name varchar(100) not null,
  channel varchar(20) not null,        -- ATM, POS, MOBILE, ONLINE, USSD, CARD, AGENT, SWIFT, BRANCH
  event_type varchar(50) not null,
  severity varchar(20) not null,       -- CRITICAL, HIGH, MEDIUM, LOW
  status varchar(20) default 'OPEN',   -- OPEN, RESOLVED, CLOSED, ESCALATED
  error_message text,
  customer_notified boolean default false,
  operations_sms_sent boolean default false,
  created_at timestamp default now()
);

-- 5. unlock_requests table
create table if not exists public.unlock_requests (
  id uuid default uuid_generate_v4() primary key,
  reference_code varchar(20) not null,
  customer_name varchar(100) not null,
  account_no varchar(20) not null,
  branch_code varchar(10) not null,
  request_type varchar(20) not null,
  status varchar(20) not null, -- PENDING_APPROVAL, PENDING_VERIFICATION, COMPLETED, REJECTED
  reason text,
  approved_by varchar(50),
  created_at timestamp default now(),
  resolved_at timestamp
);

-- 6. sms_templates table
create table if not exists public.sms_templates (
  id uuid default uuid_generate_v4() primary key,
  code varchar(20) not null unique,
  name varchar(100) not null,
  category varchar(20) not null,
  body text not null
);

-- 7. alert_rules table
create table if not exists public.alert_rules (
  id integer primary key generated always as identity,
  code varchar(20) not null unique,
  name varchar(100) not null,
  channel varchar(20) not null,
  active boolean default true,
  threshold integer default 1
);

-- 8. audit_logs table
create table if not exists public.audit_logs (
  id uuid default uuid_generate_v4() primary key,
  actor_username varchar(50) not null,
  action varchar(50) not null,
  entity_type varchar(50) not null,
  entity_id varchar(100),
  detail text,
  ip_address varchar(45),
  created_at timestamp default now()
);
```

### 3.2 Seed Initial Data

In Supabase SQL Editor, seed the reference data:

```sql
-- Insert alert rules
insert into public.alert_rules (code, name, channel, active, threshold) values
('ATM_FAILURE', 'ATM transaction failure', 'ATM', true, 1),
('POS_LIMIT', 'POS limit exceeded', 'POS', true, 3),
('MOBILE_TIMEOUT', 'Mobile timeout', 'MOBILE', true, 2);

-- Insert SMS templates
insert into public.sms_templates (code, name, category, body) values
('TXN_DEBIT', 'Debit notification', 'TRANSACTION', 'A debit was made on your account.'),
('TXN_CREDIT', 'Credit notification', 'TRANSACTION', 'A credit was made on your account.'),
('OTP', 'Verification code', 'OTP', 'Your verification code is {{code}}.'),
('BRANCH_NOTICE', 'Branch notice', 'MARKETING', 'A notice from Bunna Bank.');

-- Insert branch data (matching the 62+ branches from mock data)
-- (You can insert all 200+ branches or a subset for testing)

-- Create admin user
insert into public.users (username, full_name, role, branch_code, is_active) values
('demo.supervisor', 'Demo Supervisor', 'SUPER_ADMIN', null, true),
('admin', 'Administrator', 'SUPER_ADMIN', null, true),
('demo.manager', 'Demo Manager', 'BRANCH_MANAGER', '101', true),
('demo.officer', 'Demo Officer', 'OFFICER', '101', true),
('demo.teller', 'Demo Teller', 'TELLER', '101', true),
('demo.compliance', 'Demo Compliance', 'COMPLIANCE', null, true),
('demo.it', 'Demo IT', 'IT_ADMIN', null, true);
```

### 3.3 Configure Supabase in the Frontend

#### 3.3.1 Add Supabase SDK

The Vite project already has dependencies. Just set the environment variables:

```powershell
# In client/ directory PowerShell
set VITE_SUPABASE=true
set VITE_PUBLIC_SUPABASE_URL="https://your-project-ref.supabase.co"
set VITE_PUBLIC_SUPABASE_ANON_KEY="your-anon-key-here"
```

Or add to your `.env` file (create if not exists):
```
VITE_SUPABASE=true
VITE_PUBLIC_SUPABASE_URL=https://xyz123.supabase.co
VITE_PUBLIC_SUPABASE_ANON_KEY=eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...
```

#### 3.3.2 The axios.js Already Handles Supabase

The `axios.js` file I modified earlier includes Supabase mode support. When `VITE_SUPABASE=true`:
- The API base URL remains `/api` (Supabase Edge Functions can proxy)
- `api.isSupabaseMode()` returns `true`
- `api.getSupabase()` returns the initialized Supabase client
- All API calls automatically include `x-supabase-mode` header

**No code changes needed** - just set the environment variables!

---

## 📦 Phase 4: Spring Boot Backend Configuration

### 4.1 Spring Boot Project Structure

Create a Spring Boot project with these dependencies:
- Web (Spring MVC)
- Data JPA / R2DBC (PostgreSQL)
- Security (JWT or session-based)
- Flyway or Liquibase (database migration)

### 4.2 Application Properties

```properties
# server.port=8080 (default)
spring.datasource.url=jdbc:postgresql://localhost:5432/bunna_bank
spring.datasource.username=bunna_user
spring.datasource.password=bunna_pass
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.PostgreSQLDialect

# Spring Security settings
spring.security.user.name=admin
spring.security.user.password=Admin@123

# Bunna Bank settings
bunna.api.prefix=/api
bunna.mock-mode-enabled=false
```

### 4.3 Key API Endpoints

The Spring Boot backend should expose these endpoints (matching the mock adapter logic):

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/api/auth/login` | POST | Login with username/password |
| `/api/auth/demo-login` | POST | Demo login by role |
| `/api/auth/me` | GET | Get current user profile |
| `/api/auth/logout` | POST | Logout/invalidate session |
| `/api/customers/search` | GET | Search customers |
| `/api/customers/transactions` | GET | Get customer transactions |
| `/api/reports/summary` | GET | Account summary report |
| `/api/branches` | GET | List all branches |
| `/api/users` | GET | List users (role-filtered) |
| `/api/audit/logs` | GET | Audit log events |
| `/api/cbs-users` | GET | CBS users list |
| `/api/cbs-users/stats` | GET | CBS user statistics |
| `/api/unlock/requests` | GET | Unlock requests list |
| `/api/unlock/stats` | GET | Unlock request statistics |
| `/api/sms/messages` | GET | SMS messages list |
| `/api/sms/stats` | GET | SMS statistics |
| `/api/alerts` | GET | Channel alerts list |
| `/api/alerts/stats` | GET | Alert statistics |

### 4.4 Sample Login Controller

```java
@RestController
@RequestMapping("/api/auth")
public class LoginController {

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        // Authenticate against PostgreSQL
        // Return { token, user }
    }

    @PostMapping("/demo-login")
    public ResponseEntity<?> demoLogin(@RequestBody DemoLoginRequest request) {
        // Look up user by role from database
        // Return { token, user }
    }

    @GetMapping("/me")
    public ResponseEntity<UserDTO> getCurrentUser(@AuthenticationPrincipal UserDetails user) {
        // Return current user profile
    }
}
```

### 4.5 CORS Configuration

Ensure CORS allows the frontend origin:

```java
@Configuration
public class CorsConfig implements WebMvcConfigurer {
    
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins("http://localhost:5173")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true);
    }
}
```

---

## 🔄 Phase 5: Mode Switching Workflow

### 5.1 Development Workflow (Mock Mode)

```powershell
# Start frontend with mock mode
cd client
set VITE_MOCK=true
npm run dev

# Access: http://localhost:5173/login
# Click role buttons to test all 6 demo roles
# No backend required - all data from local JSON
```

### 5.2 Testing with Supabase

```powershell
# Configure Supabase environment variables
set VITE_SUPABASE=true
set VITE_PUBLIC_SUPABASE_URL=https://xyz123.supabase.co
set VITE_PUBLIC_SUPABASE_ANON_KEY=eyJ...

# Start frontend
cd client
npm run dev

# System connects to Supabase REST API
# All the same features work, but data comes from PostgreSQL
```

### 5.3 Testing with Real Backend

```powershell
# Clear mock/supabase flags
set VITE_MOCK=
set VITE_SUPABASE=

# Start frontend
cd client
npm run dev

# System connects to Spring Boot on http://localhost:8080/api
# Backend handles all authentication and data
```

### 5.3 Production Deployment

```powershell
# Production: Spring Boot backend + Supabase PostgreSQL
# Set only VITE_SUPABASE=true (or leave both false if using direct backend)
# Frontend connects to Supabase Edge Functions or backend API

# Or: VITE_MOCK=false, VITE_SUPABASE=false, VITE_API_URL=https://api.yourdomain.com
# Frontend connects to production backend
```

---

## 📊 Phase 6: Data Migration from Mock to Supabase

### 6.1 Export Current Mock Data

The mock JSON files can be exported and used as seed data:

```json
// users.json - 20 users with all roles
// accounts.json - 14 accounts with Finacle fields
// sms.json - 30 SMS messages
// alerts.json - 15 channel alerts
```

### 6.2 Import to Supabase

Use the SQL seed scripts provided in Phase 3.2, or use Supabase's data export/import feature.

### 6.3 Map Mock Fields to Supabase

| Mock Field | Supabase Column | Notes |
|------------|----------------|-------|
| `username` | `username` | Unique, indexed |
| `role` | `role` | VARCHAR(20) |
| `branchCode` | `branch_code` | NULL for wide-role users |
| `FORACID` | `foracid` | Account Number, unique |
| `CUST_ID` | `cust_id` | Customer ID |
| `SCHM_TYPE` | `schm_type` | Scheme Type |
| `CLRBAL` | `clr_bal` | Clear Balance (ETB) |
| `LIEN_AMT` | `lien_amt` | Lien Amount |
| `status` | `account_status` | A/D/F/C codes |
| SMS `status` | `status` | DELIVERED/FAILED/etc. |
| Alert `severity` | `severity` | CRITICAL/HIGH/MEDIUM/LOW |
| Alert `channel` | `channel` | ATM/POS/etc. |

---

## 🎨 Phase 7: UI/UX Modernization

### 7.1 Color Scheme & Branding

The existing UI uses Bunna Bank colors:
- Primary: `#3d1209` (dark brown)
- Accent: `#ae7105` (amber/gold)
- Secondary: `#2d0d07` (darker brown)

### 7.2 Enhanced Features

1. **Role-based disabling**: Butmenus disabled based on permissions
2. **Branch scoping visual indicator**: Show "Branch 101" badge when scoped
3. **Loading states**: Spinners on all API calls
4. **Error boundaries**: Graceful error handling (already has ErrorBoundary in App.jsx)
5. **Toast notifications**: For login success/failure, data loaded status

### 7.3 Performance Optimizations

1. **Query optimization**: Add indexes on `username`, `foracid`, `branch_code`
2. **Pagination**: For users, accounts, SMS lists (add `page`, `per_page` params)
3. **Debounced searches**: For customer search inputs
4. **Local caching**: Store auth token in memory, retry on session expiry
5. **Connection pooling**: Backend HikariCP configuration

---

## ⚠️ Phase 8: Troubleshooting

### 8.1 Common Issues

| Problem | Cause | Fix |
|---------|-------|-----|
| "Failed to resolve import '../api/axios'" | Vite module analysis error | Ensure axios.js has proper exports (fixed) |
| Mock mode not loading | VITE_MOCK not set | Run `set VITE_MOCK=true` in PowerShell |
| Supabase connection failed | Wrong URL/Key | Check environment variables |
| 401 Unauthorized from backend | Session expired | Clear localStorage, re-login |
| Branch data showing wrong scope | Missing branch_code filter | Ensure user has branchCode set |
| Network errors | Backend not running | Start Spring Boot on port 8080 |

### 8.2 Debug Mode

Enable debug logging by adding to `.env`:
```
VITE_LOG_LEVEL=debug
```

Then check the browser console and PowerShell output for:
- "Mock mode enabled - serving local JSON data"
- "Supabase mode enabled - connecting to Supabase backend"
- "Spring Boot backend mode - calling real API"

---

## ✅ Phase 9: Quick Start Checklist

### For Mock Mode Testing (Recommended Starting Point):
- [ ] `set VITE_MOCK=true` in PowerShell
- [ ] `cd client && npm run dev`
- [ ] Open `http://localhost:5173/login`
- [ ] Click all 6 role buttons
- [ ] Test Users, Accounts, SMS, Alerts features
- [ ] Switch between roles
- [ ] Verify mock data counts (20 users, 14 accounts, 30 SMS, 15 alerts)

### For Supabase Mode:
- [ ] Set up Supabase project and tables (Phase 3)
- [ ] `set VITE_SUPABASE=true`
- [ ] `set VITE_PUBLIC_SUPABASE_URL=...`
- `set VITE_PUBLIC_SUPABASE_ANON_KEY=...`
- [ ] `npm run dev`
- [ ] Verify data loads from Supabase

### For Spring Boot Backend:
- [ ] Start Spring Boot on port 8080
- [ ] Clear env variables: `set VITE_MOCK=` and `set VITE_SUPABASE=`
- [ ] `npm run dev`
- [ ] Verify backend API responses
- [ ] Test login with `admin`/`Admin@123`

---

## 🆘 Need Help?

**Issues with this setup:**
1. Vite build errors → Check `.env` file syntax
2. Mock data not loading → Verify `VITE_MOCK=true` is set
3. Supabase errors → Check Supabase project is active and tables exist
4. Backend connection failed → Ensure Spring Boot is running on port 8080
5. Role permissions not working → Check user role in database matches expected values

**Contact:** Review the code changes made to `axios.js`, `Login.jsx`, and `mockApi.js` for the complete fix details.

---
**Setup Complete** - Follow the Quick Start Checklist above to begin testing!