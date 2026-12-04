# Bunna Bank Customer 360 - Demo Test Guide

This guide is for a reviewer or demo presenter. It lists the exact demo logins, seeded records, role boundaries, feature-by-feature test steps, expected results, and the review findings that should be addressed before a production rollout.

All values below were read from a running `demo` profile on **2026-12-04**. The demo database is H2 in memory, so it is recreated every time the backend restarts. If a count or ID differs, restart the backend and repeat the test.

---

## 1. Start the demo

### Backend

```powershell
cd C:\dev\Bunna-Bank-Customer-360-portal\backend
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-25.0.5.8-hotspot"
.\mvnw.cmd -DskipTests package
java -jar target\customer360-api-1.0.0.jar --spring.profiles.active=demo
```

The API is at **http://localhost:8080**. Health check:

```powershell
Invoke-RestMethod http://localhost:8080/api/health
```

### Frontend

```powershell
cd C:\dev\Bunna-Bank-Customer-360-portal\client
npm install
npm run dev
```

Open **http://localhost:5173**. Vite proxies `/api` to port `8080`.

### Reset the demo

Stop the backend with `Ctrl+C` and start it again. H2 is in-memory with `ddl-auto=create-drop`, so every seed, SMS, alert, user, unlock request, and audit event returns to the baseline described here. The frontend can stay running.

> The first page after login shows a **Demo environment** banner with the role and the first permissions. This is expected.

---

## 2. Demo logins and access

### 2.1 One-click demo logins

The right side of the login page has six buttons. They call `POST /api/auth/demo-login` and sign in as dedicated seeded accounts. No password is needed.

| Button | Demo account | Role | Branch scope |
| --- | --- | --- | --- |
| Super Admin | `demo.supervisor` | `SUPER_ADMIN` | Bank-wide |
| Branch Manager | `demo.manager` | `BRANCH_MANAGER` | Main, SOL `101` |
| Officer | `demo.officer` | `OFFICER` | Main, SOL `101` |
| Teller | `demo.teller` | `TELLER` | Main, SOL `101` |
| Compliance | `demo.compliance` | `COMPLIANCE` | Bank-wide |
| IT Admin | `demo.it` | `IT_ADMIN` | Bank-wide |

All dedicated demo accounts use password **`Demo@123`** if you want to type the login instead of using the button.

### 2.2 Named password logins

| Username | Password | Role | Branch scope |
| --- | --- | --- | --- |
| `admin` | `Admin@123` | Super Administrator | Bank-wide |
| `manager` | `Manager@123` | Branch Manager | Main, `101` |
| `officer` | `Officer@123` | Customer Service Officer | Main, `101` |
| `teller` | `Teller@123` | Teller | Main, `101` |
| `compliance` | `Compliance@123` | Compliance & Audit | Bank-wide |
| `itadmin` | `Itadmin@123` | IT Administrator | Bank-wide |
| `demo` | `demo` | Customer Service Officer | Main, `101` |

### 2.3 Role and navigation matrix

| Capability | Super Admin | Branch Manager | Officer | Teller | Compliance | IT Admin |
| --- | --- | --- | --- | --- | --- | --- |
| Customer search and transactions | Yes, all | Yes, `101` | Yes, `101` | Yes, `101` | Yes, all | Yes, all |
| Reports | Yes, all | Yes, `101` | Yes, `101` | Yes, `101` | Yes, all | Yes, all |
| Branches page | Yes, all + create | Yes, `101` only | Yes, `101` only | Yes, `101` only | Yes, all | Yes, all |
| Create branch | Yes | No | No | No | No | No |
| Unlock CBS users | Yes, all | Yes, `101` | No | No | View only, all | Yes, all |
| ERP password reset | Yes | Yes, `101` | No | No | No | Yes |
| Customer account unlock | Request + approve | Request + approve, `101` | Request + verify, `101` | Request + verify, `101` | Approve only, all | View only, all |
| SMS Center | Full | Full, bank-wide data | Send + view, bank-wide data | View only, bank-wide data | View only, bank-wide data | No SMS nav |
| Channel Alerts | Full | Manage, bank-wide data | View only, bank-wide data | View only, bank-wide data | Manage, bank-wide data | Manage, bank-wide data |
| Users & Roles | Yes, all | Yes, `101`, Officer/Teller only | No | No | No | Yes, all |
| Audit Trail | Yes | Yes, bank-wide data | No | No | Yes, bank-wide data | Yes, bank-wide data |
| IT Support / Network Info | Yes | Yes | Yes | Yes | Yes | Yes |

> **Important review point:** SMS, channel alerts, and audit are currently **not branch-scoped**. A branch manager sees every branch's SMS, every alert, and every audit event. This is called out in section 9.

---

## 3. Baseline seed inventory

After a clean backend start, after the failure monitor's first scan (about 20 seconds), and after SMS `#7` retries (about two minutes):

| Item | Baseline |
| --- | --- |
| Staff users | 20 |
| Branches | 20 |
| Districts | 11 |
| Customers | 60 |
| Accounts | 77 |
| Total clear balance | ETB `6,139,432.50` |
| Accounts by report status | active `52`, inactive `25`, frozen `11`, dormant `8`, closed `6` |
| Accounts with lien | 18 |
| CBS users | 20 total, 16 active, 4 locked |
| Unlock requests | 4 total: 2 pending, 1 completed, 1 rejected |
| SMS templates | 10 |
| SMS messages | 40 total: 33 delivered, 2 sent, 1 scheduled, 0 retrying, 2 failed, 2 blocked |
| SMS delivery rate | `82.5%` |
| Estimated SMS cost | ETB `20.65` |
| Alert rules | 9 |
| Channel alerts | 16 total: 12 open, 2 acknowledged, 2 resolved |
| Channel events | 19, including 3 duplicate/cooldown events |
| Alert severity mix | 3 critical, 5 high, 4 medium, 4 low |
| Audit seed | 5 base events; count grows with every login and action |

The `inactive` report figure is "all accounts that are not active", so frozen, dormant, and closed are subsets of it.

**Timing note:** For the first ~2 minutes after startup, SMS `#7` is `RETRYING`, so the SMS stats show 32 delivered and 1 retrying (`80.0%`). If you open the alerts page before the monitor's first scan (about 20 seconds after startup), it shows 12 alerts and 8 open rather than 16 and 12. The table above is the settled baseline.

### 3.1 All seeded branches

| SOL | Code | Name | District |
| --- | --- | --- | --- |
| 101 | `MAIN` | Main | Main |
| 102 | `HAYAHULET MAZORIA` | Hayahulet Mazoria | East A.A District |
| 103 | `MESALEMIA` | Mesalemia | West A.A District |
| 104 | `BOLEMEDHANIALEM` | Bole Medhanialem | East A.A District |
| 105 | `ADAMA` | Adama | Adama Area Office |
| 106 | `GENET` | Genet | South A.A District |
| 107 | `BAHIR DAR` | Bahir Dar | Bahir Dar District |
| 108 | `AYER TENA` | Ayer Tena | South A.A District |
| 109 | `HABTE GIORGIS` | Habte Giorgis | West A.A District |
| 110 | `ASIRA SIMINT MAZORIA` | Asira Simint Mazoria | West A.A District |
| 111 | `BEKLO BET` | Beklo Bet | South A.A District |
| 112 | `MEKELE` | Mekele | Mekele District |
| 113 | `MERKATO` | Merkato | West A.A District |
| 114 | `GONDER` | Gonder | Bahir Dar District |
| 115 | `HOSSANA` | Hossana | Hawassa Area Office |
| 116 | `BICHENA` | Bichena | Debre Markos Area Office |
| 117 | `KOBO` | Kobo | Dessie District |
| 118 | `JIMMA` | Jimma | Jimma Area Office |
| 119 | `HAWASSA` | Hawassa | Hawassa Area Office |
| 120 | `KOTEBE` | Kotebe | East A.A District |

Branch `101` details: manager `Ato Zena Asefa`, phone `011-158-08-84`, district `Main`, region `Addis Ababa`, location `Bole Sub-City, Addis Ababa`.

---

## 4. Exact seed records

### 4.1 Branch 101 accounts (the branch-scoped demo)

Branch `101` has 4 customers and 6 accounts, all active, with 1 lien account and a total clear balance of **ETB `710,996.25`**.

| Account | Customer ID | Customer | Phone | Type | Status | Clear balance | Lien |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `1019501030289` | `RC4410155` | TIBEBU TEFERI FENTIE | `0911234567` | SBA | Active | `1,368.25` | `0.00` |
| `1019501030290` | `RC4410155` | TIBEBU TEFERI FENTIE | `0911234567` | CAA | Active | `24,500.00` | `0.00` |
| `1000567890` | `RC7743456` | MERON TADESSE ALEMU | `0944567890` | TDA | Active | `500,000.00` | `500,000.00` |
| `2019000021` | `RC9000021` | EDEN ABERA DEMO | `0921000021` | SBA | Active | `30,159.00` | `0.00` |
| `2020000021` | `RC9000021` | EDEN ABERA DEMO | `0921000021` | CAA | Active | `123,431.00` | `0.00` |
| `2019000022` | `RC9000022` | FIKRU BEKELE DEMO | `0921000022` | SBA | Active | `31,538.00` | `0.00` |

`1019501030289` has **10 transactions**, including:

| Date | Amount | Channel | Status | Description |
| --- | --- | --- | --- | --- |
| 2026-12-04 | `2,500.00` | ATM | FAILED | ATM cash withdrawal |
| 2026-12-03 | `15,000.00` | BRANCH | SUCCESS | Salary Deposit |
| 2026-12-02 | `2,500.00` | ATM | SUCCESS | ATM Withdrawal |
| 2026-12-01 | `500.00` | USSD | FAILED | USSD balance transfer |
| 2026-12-01 | `800.00` | MOBILE | SUCCESS | Utility Bill Payment |
| 2026-11-29 | `5,000.00` | ONLINE | SUCCESS | Transfer Received |
| 2026-11-27 | `1,200.00` | POS | SUCCESS | POS Purchase |
| 2026-11-24 | `300.00` | MOBILE | SUCCESS | Mobile Recharge |
| 2026-11-19 | `20,000.00` | BRANCH | SUCCESS | Business Income |
| 2026-11-14 | `500.00` | ONLINE | FAILED | Failed Transfer |

### 4.2 Cross-branch records for isolation tests

These records must be invisible or denied to the branch `101` roles.

| Branch | Account | Customer ID | Customer | Phone | Status | Clear balance |
| --- | --- | --- | --- | --- | --- | --- |
| `102` | `1000345678` | `RC5521234` | TIGIST BEKELE WORKU | `0922345678` | Active | `340,200.00` |
| `103` | `1000456789` | `RC6632345` | DAWIT HAILE GEBRE | `0933456789` | Frozen | `8,900.50` |
| `104` | `1000678901` | `RC8854567` | SOLOMON TESFAYE BEKELE | `0955678901` | Dormant | - |
| `107` | `1000901234` | `RC2187890` | YONAS MEKONNEN TADESSE | `0934567890` | Frozen | `156,000.00` |
| `113` | `1001123456` | `RC4309012` | GETACHEW ALEMAYEHU BEKELE | `0956789012` | Active | `880,000.00` |
| `105` | `1000789012` | `RC9965678` | ABEBE BIKILA DEMISSIE | `0912345678` | Active | `76,500.00` |
| `102` | `1001012345` | `RC3298901` | SARA AHMED MOHAMMED | `0945678901` | Active | `43,250.00` |
| `106` | `1000890123` | `RC1076789` | HANA GIRMA WOLDE | `0923456789` | Active | `12,400.75` |

Branch report rows for comparison:

| Branch | Accounts | Active | Frozen | Dormant | Closed | Lien | Balance |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `101` | 6 | 6 | 0 | 0 | 0 | 1 | `710,996.25` |
| `102` | 4 | 3 | 0 | 0 | 1 | 0 | `431,357.00` |
| `103` | 4 | 2 | 2 | 0 | 0 | 2 | `233,084.50` |

### 4.3 Branch 101 staff and CBS users

Branch `101` has 11 staff users: 9 active, 2 locked. Two are Branch Managers, so the Users page shows **privileged = 2**.

| ID | User ID | Full name | Role | Status |
| --- | --- | --- | --- | --- |
| 4 | `manager` | Selam Tesfaye | Branch Manager | Active |
| 5 | `officer` | Daniel Bekele | Officer | Active |
| 6 | `teller` | Meron Haile | Teller | Active |
| 7 | `demo` | Demo User | Officer | Active |
| 9 | `demo.manager` | Demo Branch Manager | Branch Manager | Active |
| 10 | `demo.officer` | Demo Officer | Officer | Active |
| 11 | `demo.teller` | Demo Teller | Teller | Active |
| 14 | `cbs101.officer` | Getachew Desta | Officer | **Locked** |
| 15 | `cbs101.teller` | Hirut Alemu | Teller | **Locked** |
| 16 | `cbs101.service` | Rahel Tesfaye | Officer | Active |
| 17 | `cbs101.support` | Nahom Girma | Teller | Active |

Branch `102` CBS users for cross-branch denial:

| ID | User ID | Full name | Role | Status |
| --- | --- | --- | --- | --- |
| 18 | `cbs102.manager` | Bersabeh Kassa | Branch Manager | Active |
| 19 | `cbs102.officer` | Samuel Tadesse | Officer | **Locked** |
| 20 | `cbs102.teller` | Liya Bekele | Teller | **Locked** |

Bank-wide CBS stats for Super Admin, Compliance, and IT Admin: **20 total, 16 active, 4 locked**.

### 4.4 Seeded unlock requests

| ID | Reference | Customer | Account | Branch | Type | Status | Requested by |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | `UNL-100001` | DAWIT HAILE GEBRE | `1000456789` | `103` | UNLOCK | `PENDING_APPROVAL` | `demo.officer` |
| 2 | `UNL-100002` | MERON TADESSE ALEMU | `1000567890` | `101` | RESET | `PENDING_VERIFICATION` | `demo.teller` |
| 3 | `UNL-100003` | SOLOMON TESFAYE BEKELE | `1000678901` | `104` | UNLOCK | `COMPLETED` | `officer` |
| 4 | `UNL-100004` | YONAS MEKONNEN TADESSE | `1000901234` | `107` | UNLOCK | `REJECTED` | `teller` |

Request `2` is intentionally visible to branch `101` but it has **no seeded OTP hash**, so it cannot be verified or approved. Use a newly created request to demonstrate the full OTP flow. This is a review finding.

Expected unlock page stats:

| Login | Requests listed | Pending | Completed | Rejected | Total |
| --- | --- | --- | --- | --- | --- |
| Super Admin | 4 | 2 | 1 | 1 | 4 |
| Compliance | 4 | 2 | 1 | 1 | 4 |
| Branch Manager | 1 (request 2 only) | 1 | 0 | 0 | 1 |
| Teller | 1 (request 2 only) | 1 | 0 | 0 | 1 |
| Officer | 0 (request 1 is branch 103 and is hidden) | 1 | 0 | 0 | 1 |
| IT Admin | 0 | 0 | 0 | 0 | 0 |

> The Officer row is inconsistent: the stats count the officer's branch-103 request, but the list filters it out. This is a review finding.

### 4.5 SMS templates

The 10 seeded templates are:

| Code | Name | Category |
| --- | --- | --- |
| `TXN_DEBIT` | Debit transaction alert | TRANSACTION |
| `TXN_CREDIT` | Credit transaction alert | TRANSACTION |
| `OTP` | One-time password | OTP |
| `ACCOUNT_UNLOCK` | Account unlock notice | SERVICE |
| `BRANCH_NOTICE` | Branch notice | MARKETING |
| `TXN_FAILED_CUSTOMER` | Failed transaction customer notice | TRANSACTION |
| `TXN_FAILED_OPS` | Failed transaction operations alert | ALERT |
| `FRAUD_ALERT_CUSTOMER` | Suspicious transaction customer notice | ALERT |
| `TXN_REVERSAL` | Transaction reversal notice | TRANSACTION |
| `CHANNEL_OUTAGE_OPS` | Channel outage operations notice | ALERT |

### 4.6 Stable SMS samples

On a fresh seed, messages `1` to `9` are the hand-seeded samples. Messages `10` onward are generated by the alert engine and the transaction failure monitor.

| ID | Template | Phone | Category | Status | Failure code | Notes |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | `TXN_DEBIT` | `0911234567` | TRANSACTION | DELIVERED | - | TIBEBU debit alert |
| 2 | `TXN_CREDIT` | `0922345678` | TRANSACTION | DELIVERED | - | TIGIST credit alert |
| 3 | `OTP` | `0933456789` | OTP | SENT | - | Seed OTP `481920` |
| 4 | `BRANCH_NOTICE` | `0944567890` | MARKETING | SENT | - | Branch notice |
| 5 | - | `0955678901` | ALERT | FAILED | `HANDSET_UNREACHABLE` | 3/3 attempts |
| 6 | `BRANCH_NOTICE` | `0911234567` | MARKETING | SCHEDULED | - | About 6 hours after backend start |
| 7 | `TXN_DEBIT` | `0922345678` | TRANSACTION | `RETRYING`, then `DELIVERED` | `PROVIDER_TIMEOUT` (cleared on delivery) | Seeded retry sample; scheduler retries it about 2 minutes after startup |
| 8 | `BRANCH_NOTICE` | `0955678901` | MARKETING | BLOCKED | `OPTED_OUT` | Opt-out sample |
| 9 | - | `0966778899` | ALERT | FAILED | `HANDSET_UNREACHABLE` | Best stable failure sample |

SMS `#9` timeline:

`CREATED -> QUEUED -> DISPATCHED -> SENT -> FAILED -> RETRY_EXHAUSTED`

SMS `#6` timeline:

`CREATED -> SCHEDULED`

SMS `#7` is the seeded retry case: it starts as `RETRYING` with `PROVIDER_TIMEOUT`, then the scheduler retries it about two minutes after startup. With `auto-deliver=true`, it becomes `DELIVERED` and the failure code is cleared. Use `#9` when you need a failure that stays failed.

### 4.7 SMS opt-out

| Phone | Active | Reason | Source |
| --- | --- | --- | --- |
| `0955678901` | Yes | Customer replied STOP | `INBOUND_SMS` |

### 4.8 Alert rules

Rules are evaluated by ascending priority. The first active match wins, then a built-in fallback rule prevents silent drops.

| Priority | Code | Matches | Severity | Customer SMS | Ops SMS | Cooldown |
| --- | --- | --- | --- | --- | --- | --- |
| 10 | `FRAUD_CRITICAL` | `FRAUD_SUSPECTED` | CRITICAL | Yes | Yes | 30 min |
| 15 | `SYSTEM_ERROR_OPS` | `SYSTEM_ERROR` | CRITICAL | No | Yes | 5 min |
| 20 | `SWIFT_HIGH_VALUE` | SWIFT, amount >= 100,000 | CRITICAL | Yes | Yes | 30 min |
| 30 | `HIGH_VALUE_FAILURE` | Any channel, amount >= 25,000 | HIGH | Yes | Yes | 15 min |
| 40 | `MOBILE_TIMEOUT` | MOBILE, `TXN_TIMEOUT` | HIGH | Yes | Yes | 10 min |
| 45 | `API_PROVIDER_ERROR` | API, `PROVIDER_ERROR` | HIGH | Yes | Yes | 10 min |
| 50 | `ATM_FAILURE` | ATM, any failure | MEDIUM | Yes | Yes | 10 min |
| 60 | `CARD_AUTH` | CARD, `AUTH_FAILURE` | MEDIUM | Yes | Yes | 10 min |
| 900 | `DEFAULT_FAILURE` | Catch-all | LOW | Yes | Yes | 15 min |

### 4.9 Seeded channel alerts

The demo covers every channel: ATM, POS, MOBILE, ONLINE, USSD, CARD, API, SWIFT, BRANCH, and AGENT. Search by customer name, account number, or error code. The `ALR-...` reference includes a backend-start timestamp, so it changes after a restart; the numeric ID is stable only for a fresh seed and is not displayed in the UI.

| ID | Channel | Customer (account) | Rule | Severity | Status | Notifications |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | ATM | TIBEBU TEFERI FENTIE (`1019501030289`) | `ATM_FAILURE` | MEDIUM | ACKNOWLEDGED | Customer + ops, SMS 10 / 11 |
| 2 | MOBILE | TIGIST BEKELE WORKU (`1000345678`) | `MOBILE_TIMEOUT` | HIGH | OPEN | Customer + ops |
| 3 | ONLINE | DAWIT HAILE GEBRE (`1000456789`) | `HIGH_VALUE_FAILURE` | HIGH | OPEN | Customer + ops |
| 4 | POS | MERON TADESSE ALEMU (`1000567890`) | `DEFAULT_FAILURE` | LOW | ACKNOWLEDGED | Customer + ops |
| 5 | CARD | SOLOMON TESFAYE BEKELE (`1000678901`) | `CARD_AUTH` | MEDIUM | RESOLVED | Customer + ops |
| 6 | API | ABEBE BIKILA DEMISSIE (`1000789012`) | `HIGH_VALUE_FAILURE` | HIGH | OPEN | Customer + ops |
| 7 | USSD | HANA GIRMA WOLDE (`1000890123`) | `DEFAULT_FAILURE` | HIGH | OPEN | Customer + ops |
| 8 | SWIFT | GETACHEW ALEMAYEHU BEKELE (`1001123456`) | `SWIFT_HIGH_VALUE` | CRITICAL | OPEN | Customer + ops |
| 9 | MOBILE | YONAS MEKONNEN TADESSE (`1000901234`) | `FRAUD_CRITICAL` | CRITICAL | OPEN | Customer + ops, SMS 26 / 27 |
| 10 | ATM | SARA AHMED MOHAMMED (`1001012345`) | `SYSTEM_ERROR_OPS` | CRITICAL | OPEN | **Ops only**, SMS 28 |
| 11 | BRANCH | TIBEBU TEFERI FENTIE (`1019501030289`) | `DEFAULT_FAILURE` | MEDIUM | RESOLVED | Customer + ops |
| 12 | AGENT | ABEBE BIKILA DEMISSIE (`1000789012`) | `DEFAULT_FAILURE` | LOW | OPEN | Customer + ops |
| 13 | POS | MERON TADESSE ALEMU (`1000567890`) | `DEFAULT_FAILURE` | LOW | OPEN | Monitor-generated |
| 14 | ATM | TIBEBU TEFERI FENTIE (`1019501030289`) | `ATM_FAILURE` | MEDIUM | OPEN | Monitor-generated |
| 15 | MOBILE | TIGIST BEKELE WORKU (`1000345678`) | `DEFAULT_FAILURE` | HIGH | OPEN | Monitor-generated |
| 16 | USSD | TIBEBU TEFERI FENTIE (`1019501030289`) | `DEFAULT_FAILURE` | LOW | OPEN | Monitor-generated |

Key alert detail examples:

- Alert `1`: amount `2,500.00`, error `ATM_CASH_JAM`, acknowledged by `demo.manager`, customer SMS `10`, operations SMS `11`.
- Alert `9`: amount `48,000.00`, error `FRAUD_RISK_SCORE`, customer SMS `26`, operations SMS `27`.
- Alert `10`: no amount, error `ATM_HOST_DOWN`, `customerNotified=false`, `operationsNotified=true`, operations SMS `28`.

---

## 5. Feature test cases

All exact counts below are the fresh-seed baseline. Tests create users, branches, requests, SMS, alerts, and audit rows, so run them in order and expect later counts to grow, or restart the backend before a count-sensitive test. The notes call out where a mutation affects a later expectation.

### 5.1 Login, session, and navigation

**Test 5.1.1 - one-click login for every role**

1. Open `http://localhost:5173/login`.
2. Click each of the six demo buttons one at a time.
3. After each login, check the sidebar and the demo banner.

Expected:

| Role | Sidebar must include | Sidebar must not include |
| --- | --- | --- |
| Super Admin | Search, Reports, Unlock CBS Users, SMS Center, Channel Alerts, Branches, Users & Roles, Audit Trail, IT Support, Network Info | - |
| Branch Manager | Search, Reports, Unlock CBS Users, SMS Center, Channel Alerts, Branches, Users & Roles, Audit Trail, IT Support, Network Info | - |
| Officer | Search, Reports, Unlock CBS Users, SMS Center, Channel Alerts, Branches, IT Support, Network Info | Users & Roles, Audit Trail |
| Teller | Search, Reports, Unlock CBS Users, SMS Center, Channel Alerts, Branches, IT Support, Network Info | Users & Roles, Audit Trail |
| Compliance | Search, Reports, Unlock CBS Users, SMS Center, Channel Alerts, Branches, Audit Trail, IT Support, Network Info | Users & Roles |
| IT Admin | Search, Reports, Unlock CBS Users, Channel Alerts, Branches, Users & Roles, Audit Trail, IT Support, Network Info | SMS Center |

The demo banner shows the signed-in role and the first four permissions.

**Test 5.1.2 - password login**

1. Log out.
2. Enter `admin` / `Admin@123`.
3. Sign in.

Expected: same Super Admin dashboard. An invalid password shows `Invalid username or password`.

**Test 5.1.3 - profile refresh and logout**

1. While signed in, open the user menu in the top right.
2. Open Profile and Settings.
3. Log out.

Expected: Profile shows the server-refreshed role and branch. Logout clears local storage and returns to `/login`.

---

### 5.2 Customer 360 search and transactions

**Test 5.2.1 - branch manager search scope**

Log in as **Branch Manager**. Search each term:

| Search | Expected rows | Expected result |
| --- | --- | --- |
| `DEMO` | 3 | EDEN ABERA DEMO (`2019000021`, `2020000021`), FIKRU BEKELE DEMO (`2019000022`) |
| `TIBEBU` | 2 | `1019501030289`, `1019501030290` |
| `MERON` | 1 | `1000567890`, balance `500,000.00`, lien `500,000.00` |
| `EDEN` | 2 | `2019000021`, `2020000021` |
| `FIKRU` | 1 | `2019000022` |
| `TIGIST` | 0 | Branch 102 customer must be hidden |
| `DAWIT` | 0 | Branch 103 customer must be hidden |

The customer cards use the Finacle uppercase fields: `FORACID`, `CUST_ID`, `ACCT_NAME`, `PHONE_NO`, `SOL_ID`, `SCHM_TYPE`, `ACCT_STATUS`, `CLRBAL`, and `LIEN_AMT`.

**Test 5.2.2 - transaction drill-down**

1. As Branch Manager, search `1019501030289`.
2. Click the TIBEBU account card.

Expected: 10 transactions load. The newest row is the failed ATM cash withdrawal of `2,500.00` on 2026-12-04. The table includes BRANCH, ATM, USSD, MOBILE, ONLINE, and POS channels, with SUCCESS and FAILED statuses.

**Test 5.2.3 - cross-branch denial**

1. As Branch Manager, search `TIGIST` or `DAWIT`.

Expected: zero results. If the API is called directly with `accountNo=1000345678`, it returns HTTP `403`.

**Test 5.2.4 - minimum query length**

1. Type a single character and submit.

Expected: HTTP `400` with `Search query must be at least 2 characters`. The UI shows the message in the error banner.

**Test 5.2.5 - admin bank-wide search**

1. Log in as Super Admin.
2. Search `DEMO`.

Expected: 66 account rows across the bank. The same search as Branch Manager returns only 3.

---

### 5.3 Reports

**Test 5.3.1 - admin bank view**

Log in as **Super Admin**, open **Reports**, and stay on the Bank tab.

Expected:

| Metric | Value |
| --- | --- |
| Customers | 60 |
| Accounts | 77 |
| Branches | 20 |
| Districts | 11 |
| Active | 52 |
| Inactive | 25 |
| Frozen | 11 |
| Dormant | 8 |
| Closed | 6 |
| Lien accounts | 18 |
| Clear balance | ETB `6,139,432.50` |

The district table has 11 rows. The branch tab lets you search a branch code or name.

**Test 5.3.2 - branch manager view**

Log in as **Branch Manager**, open **Reports**.

Expected:

| Metric | Value |
| --- | --- |
| Customers | 4 |
| Accounts | 6 |
| Branches | 1 |
| Districts | 1 |
| Active | 6 |
| Inactive | 0 |
| Frozen | 0 |
| Dormant | 0 |
| Closed | 0 |
| Lien accounts | 1 |
| Clear balance | ETB `710,996.25` |

The only branch row is `101 MAIN`, and the only district row is `Main`. Branch 102 and 103 rows must not appear.

**Test 5.3.3 - branch and district tabs**

1. Open the Branch tab and search `MAIN`.
2. Open the District tab.

Expected: Branch `101 MAIN` shows 6 accounts, 6 active, 1 lien, `710,996.25`. The district tab shows `Main` with 1 branch, 6 accounts, 6 active, 1 lien, `710,996.25`.

---

### 5.4 Branches

**Test 5.4.1 - admin branch directory**

Log in as **Super Admin**, open **Branches**.

Expected: 20 branches. Search `MAIN` returns branch `101`, manager `Ato Zena Asefa`, district `Main`, region `Addis Ababa`. Search `MERKATO` returns `113`. The **Register Branch** button is visible.

**Test 5.4.2 - branch manager branch directory**

Log in as **Branch Manager**, open **Branches**.

Expected: only branch `101 MAIN` is listed. The **Register Branch** button is not visible. A direct `POST /api/branches` returns HTTP `403`.

**Test 5.4.3 - admin creates a branch (optional, mutates seed)**

1. As Super Admin, open **Branches** and click **Register Branch**.
2. Fill every required field. The UI requires the network fields even though the API ignores them:
   - SOL ID: `121`
   - Branch Name (English): `TEST`
   - Branch Name (Amharic): any text
   - Branch Manager: `Test Manager`
   - Manager Phone: `0911000999`
   - Branch Phone: `0111000999`
   - District: `Main`
   - Region: `Addis Ababa`
   - Location: `Bole, Addis Ababa`
   - LAN: `192.168.1.0/24`
   - WAN: `10.0.0.1`
   - Number of Services: `5`
3. Submit.

Expected: success screen with SOL `121`; the branch list becomes 21 rows and search `TEST` finds it. The LAN, WAN, and service count are **not persisted** by the current API. This is a review finding.

---

### 5.5 CBS user unlock and ERP password reset

**Test 5.5.1 - manager sees the branch CBS directory**

Log in as **Branch Manager**, open **Unlock CBS Users**.

Expected:

- The page title is **Unlock CBS Users**.
- Stats: CBS users `11`, Active `9`, Locked `2`, Branch scope `101`.
- The form has **User ID**, **Remarks**, a green **UnLock** button, and a red **Clear** button.
- The directory lists 11 branch-101 users. Locked rows: `cbs101.officer` (Getachew Desta) and `cbs101.teller` (Hirut Alemu).
- Active rows include `cbs101.service` (Rahel Tesfaye) and `cbs101.support` (Nahom Girma).
- Search `cbs101` narrows the directory. The All / Active / Locked filters work.

**Test 5.5.2 - unlock a locked CBS user**

1. Enter User ID `cbs101.teller`.
2. Enter Remarks `Demo unlock - teller locked out after failed attempts`.
3. Click the green **UnLock** button.

Expected: success banner `CBS user cbs101.teller (Hirut Alemu) is now unlocked.` Stats change to Active `10`, Locked `1`. The row becomes Active and offers Lock / Reset ERP actions. The audit trail records `CBS_USER_UNLOCK`.

**Test 5.5.3 - clear the form**

1. Type a User ID and Remarks.
2. Click the red **Clear** button.

Expected: both fields clear and any form message disappears.

**Test 5.5.4 - re-lock the user**

1. Find `cbs101.teller`.
2. Click **Lock**.

Expected: success banner, stats return to Active `9`, Locked `2`. This restores the demo baseline.

**Test 5.5.5 - cross-branch denial**

1. In the User ID field, enter `cbs102.teller`.
2. Click **UnLock**.

Expected: HTTP `403`; the UI shows a denial message. `cbs102.officer` and `cbs102.teller` must not be unlockable by the branch-101 manager.

**Test 5.5.6 - ERP password reset**

1. Find `cbs101.service` (Rahel Tesfaye).
2. Click **Reset ERP**.
3. In the modal, copy the one-time temporary password.
4. Log out and sign in as `cbs101.service` with that temporary password.

Expected: the modal title is **ERP password reset** and shows the temporary password once. The password is 8 characters in the form `Bn####Xy`. Login succeeds. The audit trail records `ERP_PASSWORD_RESET`. The password is only displayed once; closing the modal loses it.

**Test 5.5.7 - Compliance is view-only**

Log in as **Compliance**, open **Unlock CBS Users**.

Expected: stats show 20 total, 16 active, 4 locked. The CBS directory shows all branches. The green **UnLock** button is disabled and the page says the role can view but not unlock. No Lock / Unlock / Reset ERP row actions are shown.

**Test 5.5.8 - IT Admin is bank-wide**

Log in as **IT Admin**, open **Unlock CBS Users**.

Expected: 20 CBS users across all branches, with Lock / Unlock and Reset ERP actions. `cbs102.officer` and `cbs102.teller` are visible and manageable. The SMS Center is not in the sidebar.

---

### 5.6 Customer account unlock workflow

**Test 5.6.1 - manager sees only the branch-101 request**

Log in as **Branch Manager**, open **Unlock CBS Users**, then the **Customer Accounts** tab.

Expected: 1 request, `UNL-100002`, MERON TADESSE ALEMU, account `1000567890`, type RESET, status **Awaiting code**. Stats: Pending `1`, Completed `0`, Rejected `0`, Total `1`. Request `1` (branch 103) must not appear.

**Test 5.6.2 - the seeded pending request cannot be approved**

1. As Branch Manager, find `UNL-100002`.
2. Look for an Approve or Reject action.

Expected: no Approve/Reject action because the status is `PENDING_VERIFICATION`. The request cannot be verified because the seed has no OTP hash. This is a demo-data finding; create a new request to test the full flow.

**Test 5.6.3 - create, verify, and approve a new request**

Use an account with no open request, such as `1019501030289` (TIBEBU).

1. Log in as **Officer** or **Teller**.
2. Open **Unlock CBS Users** -> **Customer Accounts**.
3. Click **New request**.
4. Account number: `1019501030289`.
5. Request type: **Unlock / reactivate account**.
6. Reason: `Customer locked out after mobile PIN failures`.
7. Submit.
8. The modal shows a 6-digit demo OTP. Click **Use code** or type it.
9. Click **Confirm code**.

Expected: request is created with a reference such as `UNL-######`, status `PENDING_VERIFICATION`, then after verification `PENDING_APPROVAL`. The request appears in the officer/teller list for branch 101.

10. Log out and log in as **Branch Manager**.
11. Open the same page. Find the new request and click **Approve**.
12. Enter note `Identity verified; account reactivated.` and confirm.

Expected: status `COMPLETED`, approved by the manager, and the audit trail has `UNLOCK_REQUEST`, `UNLOCK_VERIFY`, and `UNLOCK_APPROVE` events. Because `1019501030289` was already active, the account status does not visibly change.

**Test 5.6.4 - optional real reactivation (mutates seed)**

To prove that approval reactivates a frozen account, use the bank-wide admin and a frozen branch-103 account.

1. Log in as **Super Admin**.
2. Create an UNLOCK request for `1000456789` (DAWIT HAILE GEBRE, frozen, branch 103).
3. Copy the demo OTP and verify it.
4. Approve the request.
5. Check Reports -> Branch `103`.

Expected: request `COMPLETED`; branch 103 changes from 2 active / 2 frozen to 3 active / 1 frozen. Restart the backend to restore the seed.

**Test 5.6.5 - branch-scope denials**

1. As Branch Manager, try to approve request `1` (`UNL-100001`, branch 103).

Expected: HTTP `403`. The request is not in the manager's list.

**Test 5.6.6 - officer/teller stats inconsistency**

1. Log in as **Officer**, open the Customer Accounts tab.

Expected current behavior on a fresh seed: Pending `1`, Total `1`, but the request list is empty. The pending count comes from the officer's branch-103 request `UNL-100001`; the list filters it out. This is a review finding, not desired behavior. If you already created a branch-101 request in 5.6.3, the officer's counts will be higher; restart the backend if you want the exact baseline.

---

### 5.7 Users & Roles

**Test 5.7.1 - manager branch scope**

Log in as **Branch Manager**, open **Users & Roles**.

Expected:

- Banner: branch scope active for branch `101`.
- Stats: Total `11`, Active `9`, Disabled `2`, Privileged `2`.
- Table lists the 11 branch-101 users from section 4.3.
- `cbs101.officer` and `cbs101.teller` are Disabled.
- Search `demo` returns the demo accounts; search `cbs102` returns zero rows.
- In the **New user** modal, the Role dropdown offers only Customer Service Officer and Teller. The table shows the current role as a badge because the manager does not have `role:assign`.
- The **New user** button is visible.

**Test 5.7.2 - admin bank-wide view**

Log in as **Super Admin**, open **Users & Roles**.

Expected: Total `20`, Active `16`, Disabled `4`, Privileged `9`. The table includes all branches and head-office users. The table role dropdown and the **New user** role dropdown include all six roles.

**Test 5.7.3 - manager creates a branch-101 user**

1. As Branch Manager, click **New user**.
2. Full name: `Test Officer 101`.
3. Username: `test.officer.101`.
4. Password: `Test@1234`.
5. Role: `Customer Service Officer`.
6. Branch code is read-only `101`; district `Main`.
7. Email: `test.officer.101@bunnabank.et`.
8. Phone: `0911000998`.
9. Click **Create user**.

Expected: success banner, user appears in the table, total becomes `12`. Log out and sign in as `test.officer.101` / `Test@1234`. The new user sees branch `101` only and has no Users or Audit navigation.

**Test 5.7.4 - disable the new user**

1. As Branch Manager, find `test.officer.101`.
2. Click **Disable**.

Expected: status becomes Disabled; active count decreases. Signing in as that user is rejected because the account is inactive.

**Test 5.7.5 - role escalation is denied**

1. As Branch Manager, create or edit a user and try to assign `SUPER_ADMIN` through the API.
2. Example: `PUT /api/users/10/role` with `{"role":"SUPER_ADMIN"}`.

Expected: HTTP `403` with `You cannot assign privileged roles`. The UI only offers Officer/Teller, so the happy path cannot attempt this.

**Test 5.7.6 - cross-branch user management**

1. As Branch Manager, call `PUT /api/users/18/status` (branch 102) or `PUT /api/users/18/role`.

Expected: HTTP `403`. `cbs102.manager` is outside branch 101.

**Test 5.7.7 - IT Admin user management**

Log in as **IT Admin**, open **Users & Roles**.

Expected: all 20 seeded users (21 if you completed 5.7.3 and did not restart), role assignment enabled, and privileged roles can be assigned because IT Admin has `role:assign`. IT Admin cannot create a branch (no `branch:manage`).

---

### 5.8 SMS Center

**Test 5.8.1 - baseline stats and log**

Log in as **Super Admin** or **Branch Manager**, open **SMS Center**.

Expected stats:

| Metric | Value |
| --- | --- |
| Messages | 40 |
| Delivered | 33 |
| Failed | 2 |
| Scheduled / retrying | 1 |
| Estimated cost | ETB `20.65` |

The log shows 40 messages. The table includes phone, body, category, status, requested by, template, batch, customer, failure code, and error. Status filters include `QUEUED`, `SCHEDULED`, `SENT`, `DELIVERED`, `FAILED`, `RETRYING`, `CANCELLED`, and `BLOCKED`.

> Wait about two minutes after backend start before checking these stats. Until SMS `#7` retries, the page shows Delivered `32` and Scheduled / retrying `2` (`80.0%`).

**Test 5.8.2 - search and filters**

1. Search `HANDSET_UNREACHABLE`.
2. Filter status `FAILED`.
3. Filter status `BLOCKED`.
4. Filter category `ALERT`.

Expected: `HANDSET_UNREACHABLE` returns the two failed messages (`#5`, `#9`). `FAILED` shows 2 rows. `BLOCKED` shows `#8` and `#18` with `OPTED_OUT`. `ALERT` shows the operations and alert messages.

**Test 5.8.3 - failure timeline**

1. Open message `#9` (phone `0966778899`).
2. Inspect the Lifecycle timeline.

Expected: `CREATED -> QUEUED -> DISPATCHED -> SENT -> FAILED -> RETRY_EXHAUSTED`, attempts `3/3`, failure code `HANDSET_UNREACHABLE`, error `Handset unreachable after 3 attempts`.

**Test 5.8.4 - scheduled timeline**

1. Open message `#6` (phone `0911234567`, template `BRANCH_NOTICE`).
2. Inspect the timeline.

Expected: status `SCHEDULED`, scheduled time about 6 hours after backend start, timeline `CREATED -> SCHEDULED`. Do not cancel this message unless you want to test cancel; it is the seeded scheduled sample.

**Test 5.8.5 - retry a failed message**

1. Open message `#9`.
2. Click **Retry message**.

Expected: because `app.sms.auto-deliver=true` in demo mode, the message becomes `DELIVERED`. The timeline adds a manual-retry note, then `DISPATCHED`, `SENT`, and `DELIVERED`. The failed count drops by 1.

> Retry `#9` after you have demonstrated the failure. It is the most stable failure sample.

**Test 5.8.6 - send a single SMS**

1. Open the **Send SMS** tab.
2. Mode: **Single**.
3. Recipient: `0911234567`.
4. Category: `ALERT`.
5. Priority: `NORMAL`.
6. Language: English.
7. Message: `Bunna Bank demo: your account review is complete.`
8. Click **Send SMS**.

Expected: success toast `SMS <id> queued for 0911234567.` The log gets a new row, status quickly becomes `DELIVERED`, and the timeline has `CREATED -> QUEUED -> DISPATCHED -> SENT -> DELIVERED`. Stats increase by 1.

**Test 5.8.7 - schedule and cancel**

1. In Send SMS, set a schedule 1 hour in the future.
2. Send.
3. Find the new `SCHEDULED` row and click the cancel icon.

Expected: send toast says `scheduled`; the row is `SCHEDULED` with a next-attempt time. Cancel changes it to `CANCELLED` and writes a timeline event.

**Test 5.8.8 - bulk send with an opted-out recipient**

1. Open Send SMS and choose **Bulk**.
2. Recipients:
   ```text
   0911234567
   0922345678
   0955678901
   ```
3. Template: `BRANCH_NOTICE`.
4. Message: `Bunna Bank: branch service update for demo recipients.`
5. Send.

Expected: batch response shows `queued 2`, `skipped 1`, `invalid 0`. `0955678901` is skipped because it is opted out. The two valid messages appear in the log.

**Test 5.8.9 - opt-out enforcement**

1. Send a single `ALERT` or `MARKETING` SMS to `0955678901`.
2. Open the new message.

Expected: status `BLOCKED`, failure code `OPTED_OUT`, error `Recipient has opted out of alert SMS`, cost `0.00`. OTP and SERVICE messages are exempt.

**Test 5.8.10 - opt-out list and restore**

1. Open the **Opt-outs** tab.
2. Confirm `0955678901` is `OPTED OUT` with reason `Customer replied STOP`.
3. Click **Restore**.
4. Send a new SMS to `0955678901`.

Expected: restore shows `0955678901 re-enabled for SMS alerts.` The opt-out becomes inactive. The next message is delivered instead of blocked. Restart the backend to restore the seeded opt-out.

**Test 5.8.11 - templates**

1. Open the **Templates** tab.

Expected: 10 templates from section 4.5. Create a new template with code `DEMO_TEST`, name `Demo test`, category `ALERT`, and an English body. It appears in the list and in the Send SMS template dropdown.

**Test 5.8.12 - analytics**

1. Open the **Analytics** tab.

Expected: delivery rate `82.5%`, estimated cost `ETB 20.65`, status breakdown, category breakdown, failure reasons `HANDSET_UNREACHABLE` and `OPTED_OUT`, 7-day volume, and provider `DEMO` with 40 messages. Before SMS `#7` retries, `PROVIDER_TIMEOUT` also appears and the rate is `80.0%`.

**Test 5.8.13 - inbound SMS webhook (optional API test)**

Use a non-seeded phone for STOP/START so you do not disturb the demo opt-out.

```powershell
$base = "http://localhost:8080/api"
$inbound = @{ "X-Inbound-Token" = "demo-inbound-token" }

# BAL for TIBEBU
Invoke-RestMethod -Uri "$base/sms/inbound" -Method Post -Headers $inbound `
  -ContentType "application/json" -Body '{"from":"0911234567","text":"BAL"}'

# STOP and START for a disposable phone
Invoke-RestMethod -Uri "$base/sms/inbound" -Method Post -Headers $inbound `
  -ContentType "application/json" -Body '{"from":"0911999000","text":"STOP"}'
Invoke-RestMethod -Uri "$base/sms/inbound" -Method Post -Headers $inbound `
  -ContentType "application/json" -Body '{"from":"0911999000","text":"START"}'
```

Expected: BAL returns a masked balance reply; STOP creates an opt-out; START removes it. An invalid token returns `401`.

**Test 5.8.14 - delivery callback (optional API test)**

1. Send a new SMS and note its provider message ID from the detail modal.
2. Post a callback:

```powershell
$callback = @{ "X-Sms-Token" = "demo-callback-token" }
Invoke-RestMethod -Uri "$base/sms/callback" -Method Post -Headers $callback `
  -ContentType "application/json" `
  -Body '{"providerMessageId":"<provider-id>","status":"FAILED","failureCode":"HANDSET_UNREACHABLE","error":"Demo failure"}'
```

Expected: the message moves to `RETRYING` if attempts remain, or `FAILED` with `RETRY_EXHAUSTED` when the limit is reached. The timeline records `CALLBACK_RECEIVED` and the retry event.

---

### 5.9 Channel Alerts

**Test 5.9.1 - baseline stats**

Log in as **Super Admin** or **Branch Manager**, open **Channel Alerts**.

Expected:

| Metric | Value |
| --- | --- |
| Open alerts | 12 |
| Critical | 3 |
| Today | 14 |
| Customer notified | 15 |
| Notify rate | `100.0%` |
| Total alerts | 16 |
| Acknowledged | 2 |
| Resolved | 2 |

Tabs: **Alerts** (16), **Channel events** (19), **Alert rules** (9).

**Test 5.9.2 - filters and channel coverage**

1. Filter by channel `ATM`, then `SWIFT`, then `CARD`.
2. Filter by severity `CRITICAL`.
3. Filter by status `ACKNOWLEDGED`.
4. Search `TIBEBU`, `YONAS`, or `ATM_HOST_DOWN`.

Expected: ATM has 3 alerts, SWIFT 1, CARD 1. CRITICAL shows alerts 8, 9, 10. ACKNOWLEDGED shows alerts 1 and 4. All ten channels from section 4.9 are represented.

**Test 5.9.3 - view a customer + operations notification**

1. Open alert `1` (TIBEBU, ATM, `ALR-...`).
2. Inspect the detail panel.

Expected: severity MEDIUM, status ACKNOWLEDGED, amount `2,500.00`, error `ATM_CASH_JAM`, event ref `EVT-...`, customer SMS `10`, operations SMS `11`, acknowledged by `demo.manager`.

**Test 5.9.4 - ops-only system error**

1. Open alert `10` (SARA AHMED MOHAMMED, ATM, `ATM_HOST_DOWN`).

Expected: CRITICAL, customer notified **No**, operations notified **Yes**, operations SMS `28`. This proves the `SYSTEM_ERROR_OPS` rule does not send customer noise.

**Test 5.9.5 - acknowledge, escalate, resolve**

Use alert `2` (TIGIST, MOBILE, `MOBILE_TIMEOUT`).

1. Click **Ack**.

Expected: status `ACKNOWLEDGED`, acknowledged by the current user, open count decreases by 1.

2. Click **Escalate**.

Expected: status `ESCALATED`; a new operations SMS is created; the audit trail records the escalation.

3. Click **Resolve**, enter `Switch retry succeeded; customer confirmed the transfer.`, and confirm.

Expected: status `RESOLVED`, resolved by the current user, resolution note stored. Resolved count increases by 1.

**Test 5.9.6 - resend notifications**

1. Open alert `2` or use the row **Notify** action.
2. Click **Resend notifications**.

Expected: toast `Notifications re-sent for <reference>.` New customer and operations SMS rows appear in the SMS log. The alert's notification timestamps/IDs update.

**Test 5.9.7 - simulate a channel event**

1. Click **Simulate event**.
2. Change the **Account** to `2019000022` (FIKRU BEKELE DEMO) and keep the other defaults:
   - Channel `ATM`
   - Event type `TXN_FAILED`
   - Amount `2500`
   - Error code `ATM_CASH_JAM`
   - Error message `Cash dispenser jammed`
   - Source `DEMO_CONSOLE`
3. Click **Ingest event**.

Expected: toast `Event EVT-... processed -> ALR-... (MEDIUM)`. The alert list gets a new row for FIKRU BEKELE DEMO with severity MEDIUM, status OPEN, and two new SMS messages (customer + operations). Total alerts becomes 17 and open becomes 13. The channel events tab gets a new `NOTIFIED` event.

> The form defaults to TIBEBU's account `1019501030289`. Seeded alerts `1` and `14` already produced an ATM alert for that account, rule, and event type, so within the 10-minute cooldown the default submission is suppressed (`Suppressed by alert cooldown`) and creates no new alert. Change the account as above, or wait out the cooldown.

**Test 5.9.8 - duplicate and cooldown behavior (optional API test)**

Post the same channel event twice with the same `dedupeKey`, then post a second event for the same account/rule/event with a different `dedupeKey`:

```powershell
$headers = @{ "X-Channel-Token" = "demo-channel-token" }
$base = "http://localhost:8080/api"
$body = @{
  eventRef = "DEMO-DEDUPE-001"
  channel = "POS"
  eventType = "TXN_FAILED"
  accountNo = "2019000022"
  amount = 1200
  errorCode = "POS_LIMIT"
  errorMessage = "Daily POS limit exceeded"
  dedupeKey = "DEMO-DEDUPE-001"
} | ConvertTo-Json
$cooldown = @{
  eventRef = "DEMO-DEDUPE-002"
  channel = "POS"
  eventType = "TXN_FAILED"
  accountNo = "2019000022"
  amount = 1200
  errorCode = "POS_LIMIT"
  errorMessage = "Second POS failure inside the cooldown"
  dedupeKey = "DEMO-DEDUPE-002"
} | ConvertTo-Json

Invoke-RestMethod -Uri "$base/alerts/webhook/channel" -Method Post -Headers $headers `
  -ContentType "application/json" -Body $body
Invoke-RestMethod -Uri "$base/alerts/webhook/channel" -Method Post -Headers $headers `
  -ContentType "application/json" -Body $body
Invoke-RestMethod -Uri "$base/alerts/webhook/channel" -Method Post -Headers $headers `
  -ContentType "application/json" -Body $cooldown
```

Expected:

- First call: `eventStatus = "NOTIFIED"`, `message = "Alert created and notifications dispatched"`.
- Same `dedupeKey`: `eventStatus = "NOTIFIED"` (the original event status), `message = "Duplicate event ignored"`, with the original `alertReference`.
- Different `dedupeKey`, same account/rule/event inside the cooldown: `eventStatus = "DUPLICATE"`, `message = "Suppressed by alert cooldown"`, pointing at the first alert.

> The seeded POS alert `13` already covers MERON's account `1000567890`, so using that account makes even the first call return `Suppressed by alert cooldown`. The example above uses FIKRU's account `2019000022`, which has no recent POS alert.

**Test 5.9.9 - rules**

1. Open the **Alert rules** tab.

Expected: 9 rules in priority order, from `FRAUD_CRITICAL` (10) to `DEFAULT_FAILURE` (900). Toggle `DEFAULT_FAILURE` off and on. Create a test rule:

- Code: `DEMO_LOW_ATM`
- Name: `Demo low ATM`
- Channel: `ATM`
- Event type: `TXN_FAILED`
- Severity: `LOW`
- Priority: `5`
- Cooldown: `1`
- Customer template: `TXN_FAILED_CUSTOMER`
- Operations template: `TXN_FAILED_OPS`

Expected: the new rule appears at the top because priority 5 is lower than 10. Simulate an ATM event for `2019000022` and confirm the new rule is the matched rule. There is no delete action, so use the rule's **Disable** button after the test, or restart the backend.

**Test 5.9.10 - channel events**

1. Open the **Channel events** tab.

Expected: 19 events on a fresh seed, plus the events created by 5.9.7 and 5.9.8 if you already ran them. Statuses include `NOTIFIED` and `DUPLICATE`. Search by event ref, account, error, or transaction ref. Duplicate rows show the alert reference of the original alert.

**Test 5.9.11 - branch data exposure**

1. As Branch Manager, count the alerts and SMS.
2. Try acknowledging or resolving an alert for another branch, such as alert `2` (TIGIST, branch 102).

Expected current behavior: the manager sees all 16 alerts and can acknowledge/resolve cross-branch alerts. This is a **High** review finding. A branch manager should only see branch-101 alerts.

---

### 5.10 Audit Trail

**Test 5.10.1 - audit access**

1. Log in as **Super Admin** or **Branch Manager**, open **Audit Trail**.
2. Search `DEMO_LOGIN`, `UNLOCK`, `CBS_USER`, `ERP_PASSWORD_RESET`, `SMS`, or `USER_CREATE`.

Expected: the audit page shows events with when, actor, action, entity, and detail. The seed has 5 base events, and the count grows with every demo login and action. The page also shows events shown, total events, and distinct actors.

**Test 5.10.2 - generate audit events**

Perform these actions, then refresh the audit page:

1. Unlock `cbs101.teller` (CBS_USER_UNLOCK).
2. Reset an ERP password (ERP_PASSWORD_RESET).
3. Create a customer unlock request and verify it (UNLOCK_REQUEST, UNLOCK_VERIFY).
4. Approve the request (UNLOCK_APPROVE).
5. Send an SMS (SMS_SEND).
6. Acknowledge an alert (ALERT_ACKNOWLEDGE).
7. Create a user (USER_CREATE).
8. Create a branch as admin (BRANCH_CREATE).

Expected: each action appears with the current actor, entity type, entity ID, detail, IP address, and timestamp.

**Test 5.10.3 - branch data exposure**

1. As Branch Manager, open Audit Trail.

Expected current behavior: the manager sees all audit events, including events from other branches and head office. This is a **High** review finding if audit is meant to be branch-scoped.

---

### 5.11 IT Support and Network Info (optional demo pages)

**Test 5.11.1 - local IT knowledge base**

1. Open **IT Support**.
2. Click a quick topic such as `HACLINQ fatal error` or ask `How do I fix HACLINQ fatal error?`.

Expected: a local knowledge-base answer appears without an API key. If a Gemini API key is added through **Enable AI**, the page can call Gemini; the key is stored locally in the browser. This page is static/local and does not call the Spring Boot API.

**Test 5.11.2 - network information**

1. Open **Network Info**.
2. Search `101` or `MAIN`.
3. Open a branch row.
4. Optionally register a demo network with SOL `121`, LAN `192.168.1.0/24`, WAN `10.0.0.1`, gateway `192.168.1.1`, DNS `8.8.8.8`, bandwidth `10 Mbps`, ISP `Ethio Telecom`, VLAN `VLAN 110`, service number `1234567`, status `Online`.

Expected: the static network registry shows branch network details and a success screen. This page uses local demo data, is not backed by the Spring Boot API, and is not branch-scoped.

---

## 6. Optional API smoke test

This verifies the same values without the UI. Run from PowerShell.

```powershell
$base = "http://localhost:8080/api"

# Health
Invoke-RestMethod "$base/health"

# Admin login
$admin = Invoke-RestMethod "$base/auth/demo-login" -Method Post `
  -ContentType "application/json" -Body '{"role":"SUPER_ADMIN"}'
$h = @{ Authorization = "Bearer $($admin.token)" }

# Baseline counts
(Invoke-RestMethod "$base/users" -Headers $h).Count                    # 20
(Invoke-RestMethod "$base/branches" -Headers $h).count                 # 20
(Invoke-RestMethod "$base/customers/search?q=DEMO" -Headers $h).count  # 66
(Invoke-RestMethod "$base/reports/summary" -Headers $h).totalAccounts  # 77
(Invoke-RestMethod "$base/cbs-users/stats" -Headers $h).locked         # 4
(Invoke-RestMethod "$base/sms/stats" -Headers $h).total                # 40
(Invoke-RestMethod "$base/alerts/stats" -Headers $h).open              # 12
(Invoke-RestMethod "$base/unlock/stats" -Headers $h).total             # 4
(Invoke-RestMethod "$base/audit/logs" -Headers $h).Count               # 5 + logins/actions

# Branch manager scope
$mgr = Invoke-RestMethod "$base/auth/demo-login" -Method Post `
  -ContentType "application/json" -Body '{"role":"BRANCH_MANAGER"}'
$mh = @{ Authorization = "Bearer $($mgr.token)" }

(Invoke-RestMethod "$base/customers/search?q=DEMO" -Headers $mh).count  # 3
(Invoke-RestMethod "$base/customers/search?q=TIGIST" -Headers $mh).count # 0
(Invoke-RestMethod "$base/users" -Headers $mh).Count                     # 11
(Invoke-RestMethod "$base/branches" -Headers $mh).count                  # 1
(Invoke-RestMethod "$base/cbs-users/stats" -Headers $mh).total           # 11
(Invoke-RestMethod "$base/unlock/stats" -Headers $mh).total              # 1
```

Negative checks:

```powershell
# Manager cannot read a branch-102 account
try {
  Invoke-RestMethod "$base/customers/transactions?accountNo=1000345678" -Headers $mh
} catch {
  "HTTP $([int]$_.Exception.Response.StatusCode)"   # 403
}

# Manager cannot create a branch
try {
  Invoke-RestMethod "$base/branches" -Method Post -Headers $mh `
    -ContentType "application/json" `
    -Body '{"solId":199,"code":"TEST","name":"Test","district":"Main","region":"Addis Ababa"}'
} catch {
  "HTTP $([int]$_.Exception.Response.StatusCode)"   # 403
}

# Manager cannot unlock a branch-102 CBS user
try {
  Invoke-RestMethod "$base/cbs-users/unlock" -Method Post -Headers $mh `
    -ContentType "application/json" `
    -Body '{"userId":"cbs102.teller","remarks":"cross-branch test"}'
} catch {
  "HTTP $([int]$_.Exception.Response.StatusCode)"   # 403
}
```

---

## 7. Branch isolation acceptance checklist

Use this table as the short acceptance test for branch scoping.

| Area | Branch Manager expected | How to verify |
| --- | --- | --- |
| Customer search | Only branch 101 | `DEMO` = 3, `TIGIST` = 0, `DAWIT` = 0 |
| Transactions | Only branch 101 accounts | `1019501030289` loads; `1000345678` returns 403 |
| Reports | 4 customers, 6 accounts, 1 branch, 1 district, 1 lien, `710,996.25` | Reports page |
| Branches | Only `101 MAIN` | Branches page count = 1 |
| Users | 11 branch-101 users | Users page total = 11 |
| CBS users | 11 branch-101 users, 2 locked | Unlock page stats |
| Unlock requests | 1 request (`UNL-100002`) | Customer Accounts tab |
| SMS | **Currently all 40, bank-wide** | Review finding |
| Channel alerts | **Currently all 16, bank-wide** | Review finding |
| Audit | **Currently all events, bank-wide** | Review finding |

---

## 8. Review findings

### 8.1 Critical - self-registered branch roles become bank-wide

**Evidence:** `RegisterRequest.branchCode` is optional, the public `/register` page does not send a branch code, and `AccessService` treats a `BRANCH_MANAGER`, `OFFICER`, or `TELLER` with a null/blank `branchCode` as bank-wide. A self-registered officer therefore sees every branch's accounts and transactions.

**Reproduction:**

1. Open `/register`.
2. Register `selfreg.officer` with password `Test@1234` and role Officer.
3. Log in and search `TIGIST` or `DAWIT`.

**Current result:** cross-branch accounts are visible. **Expected:** registration must require a valid branch code, or branchless branch roles must be denied. This should be fixed before any non-demo deployment.

**Recommendation:** make `branchCode` required for branch roles at registration, validate it against `BranchRepository`, and change `AccessService` so a null branch means "no access" rather than "bank-wide". Keep bank-wide access only for `SUPER_ADMIN`, `COMPLIANCE`, and `IT_ADMIN`.

### 8.2 High - SMS, channel alerts, and audit are bank-wide for branch roles

**Evidence:** The branch manager sees all 40 SMS, all 16 alerts, and every audit event. The manager can acknowledge, escalate, resolve, and resend notifications for other branches' alerts. The branch manager can read other branches' customer phone numbers, message bodies, alert details, and audit details.

**Recommendation:** add a `branchCode` to `SmsMessage`, `AlertRecord`, and `AuditLog` (or derive it from the customer/account), then apply `AccessService.scopeBranch` to list, stats, detail, and action methods. At minimum, filter alert actions and SMS lists for branch roles and add a branch filter to the audit endpoint. If audit must remain bank-wide, restrict it to Compliance and Super Admin only.

### 8.3 High - unlock stats and list disagree for Officer/Teller

**Evidence:** `UnlockService.stats` counts every request created by the user, regardless of branch, while `UnlockService.list` filters to the caller's branch. The seeded officer (`demo.officer`) has request `UNL-100001` in branch 103, so the officer sees Pending `1`, Total `1`, but an empty list.

**Recommendation:** apply the same branch filter to stats, or show the officer's cross-branch request in the list with a clear branch label. The current combination is confusing in a demo and can hide a request that the user created.

### 8.4 Medium - seeded request `UNL-100002` cannot be verified

**Evidence:** Request `2` is `PENDING_VERIFICATION` but has no OTP hash. `verifyOtp` rejects any code when the hash is null, and `approve` requires `PENDING_APPROVAL`. The branch manager sees the request but cannot act on it.

**Recommendation:** seed a known BCrypt hash for a documented demo OTP, or seed the request as `PENDING_APPROVAL` so the approval path is demonstrable. Keep a separate new-request flow for OTP testing.

### 8.5 Medium - Unlock page title is wrong for customer-only roles

**Evidence:** The page title and navigation label are always **Unlock CBS Users**, even for Officer and Teller, who only see the **Customer Accounts** panel and have no CBS permission.

**Recommendation:** use a dynamic title and nav label, such as **Account Unlock** when `cbs:user:view` is absent, or show the Customer Accounts tab as the primary page.

### 8.6 Medium - branch registration UI and API disagree

**Evidence:** `RegisterBranch.jsx` requires LAN, WAN, and service count. `CreateBranchRequest` has no such fields, and `BranchService.create` ignores them. The success screen implies the network data was saved, but it is not stored or shown again.

**Recommendation:** either add `lan`, `wan`, and `serviceCount` to the branch entity/DTO and persist them, or remove the fields from the registration form and the preview.

### 8.7 Medium - audit endpoint is unpaginated

**Evidence:** `GET /api/audit/logs` returns every audit row. The demo count grows with every login and action, and there is no server-side actor/action/date filter.

**Recommendation:** add pagination and filters, and apply branch scope as described in 8.2. This becomes important quickly in a real deployment.

### 8.8 Low - SMS `#7` is not a stable retry sample

**Evidence:** Message `#7` is seeded as `RETRYING` with `nextAttemptAt` two minutes after startup. The scheduler dispatches it, and `auto-deliver=true` makes it `DELIVERED` shortly after the backend starts.

**Recommendation:** use `#9` for the stable failure/retry demo. If a stable `RETRYING` sample is required, seed it with a future `nextAttemptAt` or a non-deliverable demo provider result.

### 8.9 Low - branchless branch roles are a general footgun

**Evidence:** The same `AccessService` rule that enables the self-registration issue also applies to any admin-created user with a blank branch code. The Users form explicitly says "blank = bank-wide".

**Recommendation:** remove the "blank = bank-wide" behavior for branch roles, or label it clearly as a privileged head-office option and require `ROLE_ASSIGN`.

### 8.10 Low - `cbs102.manager` has district `Main`

**Evidence:** User `18` is attached to branch `102` but has district `Main`. This is a cosmetic seed inconsistency.

**Recommendation:** set the district to `East A.A District` or the correct branch district.

### 8.11 Low - Network Info is static and not branch-scoped

**Evidence:** The Network Info page uses local demo data from `branchData.js`, not the Spring Boot API, and branch roles can browse all branches' network details.

**Recommendation:** if this page is part of the demo, label it as static demo data or move it behind the same branch-scope rules as the rest of the portal.

---

## 9. Demo-data caveats

- **Alert references change on restart.** `ALR-...` and `EVT-...` include a backend-start timestamp. Search by customer, account, or error code instead of copying the reference into a script.
- **Counts grow as you test.** SMS, alerts, events, audit rows, and users increase after sends, simulations, approvals, and logins. The baseline in section 3 assumes a fresh backend.
- **SMS `#6` is scheduled about 6 hours after startup.** If the demo runs long enough, the scheduler delivers it.
- **SMS `#7` may already be delivered.** Use `#9` for a stable failure.
- **Unlock request `2` has no OTP.** Create a new request for the OTP flow.
- **`1019501030289` is already active.** Approving an UNLOCK request for it completes the workflow but does not change the account status. Use the optional branch-103 test in 5.6.4 to show real reactivation.
- **The demo resets on backend restart.** Do not rely on created users, branches, SMS, alerts, or password resets surviving a restart.

---

## 10. Quick demo script (15 minutes)

1. **Super Admin** login: show the 20 users, 20 branches, 77 accounts, and full navigation.
2. **Branch Manager** login: search `DEMO` (3 rows), open `1019501030289` (10 transactions), show Reports (`710,996.25`), Branches (1), Users (11), and Unlock (2 locked CBS users).
3. Unlock `cbs101.teller` with a remark, show the green **UnLock** and red **Clear** buttons, then re-lock it.
4. Reset the ERP password for `cbs101.service`, copy the temporary password, and optionally log in with it.
5. Create a customer unlock request for `1019501030289`, copy the demo OTP, verify it, then approve it as the manager.
6. Open **SMS Center**: show 40 messages, open `#9` for the failure timeline, retry it, and show a bulk send skipping `0955678901`.
7. Open **Channel Alerts**: show all 10 channels, open the TIBEBU ATM alert and the SARA ops-only system error, then acknowledge/resolve TIGIST's alert or simulate a new ATM event.
8. Open **Audit Trail**: search `DEMO_LOGIN` and show the actions generated by the demo.
9. Close with the review findings: branch-scoped SMS/alerts/audit and the self-registration branch issue are the main items to fix before production.
