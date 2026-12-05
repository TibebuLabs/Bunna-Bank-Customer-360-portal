# Bunna Bank Customer 360 - Offline Role Testing

Use the seeded local data to sign in as each role and browse role-scoped screens without a backend.

## ✅ Prerequisites
- Node.js + npm installed
- PowerShell or Git Bash

## 🛠️ Setup Steps

### Step 1: Optional mock mode for password login
The six demo-role buttons activate local mock mode automatically in Vite development. To use the username/password form with local mock data too, set this in **PowerShell before starting Vite**:
```powershell
$env:VITE_MOCK = "true"
```

### Step 2: Start the Frontend Dev Server
```powershell
cd 'C:\dev\Bunna-Bank-Customer-360-portal\client'
npm run dev
```

### Step 3: Wait for Server to Start
You should see:
```
VITE v5.4.21  ready in ~1000 ms
➜  Local:   http://localhost:5173/
```

Mock data loads when the login page starts. The browser developer console should show:
```
Mock mode enabled; frontend requests will use local sample data.
```

### Step 4: Open the Login Page
Open your browser and navigate to:
```
http://localhost:5173/login
```

### Step 5: You Should See the Login Page
The login page initially displays the username/password form. Click **Choose a demo role** to show the six local demo accounts:
- Brand banner at top left
- SUPER_ADMIN → bank-wide access
- BRANCH_MANAGER → branch 101 scope
- OFFICER → customer service
- TELLER → teller permissions
- COMPLIANCE → audit and compliance views
- IT_ADMIN → users and system administration

## 📋 Login Methods

### Option A - Demo Login (recommended)
1. Click **Choose a demo role**.
2. Click any role button.
3. You'll be redirected to the dashboard.
4. Log out to return to the login page and select another role.

### Option B - Traditional Login
- `admin` / `Admin@123`
- `demo.supervisor`, `demo.manager`, `demo.officer`, `demo.teller`, `demo.compliance`, or `demo.it` / `Demo@123`

## 📊 Features Per Role

| Role | Mock access |
|---|---|
| SUPER_ADMIN | All dashboard sections and bank-wide sample records |
| BRANCH_MANAGER | Customer, unlock, SMS, alert, report, user, and audit sections; branch 101 data |
| OFFICER | Customer search, unlock requests, SMS, alerts, and reports; branch 101 data |
| TELLER | Customer search, unlock requests, SMS viewing, alerts, and reports; branch 101 data |
| COMPLIANCE | Customer, unlock approvals, CBS view, SMS, alerts, reports, and audit |
| IT_ADMIN | Customer, CBS management, alerts, reports, users, and audit |

## 🔄 Testing Workflow

1. **Login** with a role button
2. **Explore** the dashboard and navigate to different features
3. **Test** each feature (Users, Accounts, SMS, Alerts, CBS Users, Unlock, Reports, Audit)
4. **Logout** by clearing localStorage or going to `/login`
5. **Select** a different role button
6. **Repeat** for all 6 roles

## 🔌 Switching Back to Real Backend

To disable mock mode and use the real backend:

1. Stop the dev server (`Ctrl+C`)
2. Remove the environment variable: `$env:VITE_MOCK = ""`
3. Restart the frontend: `npm run dev`
4. The UI will now call the real backend on port 8080

## 📁 Key Files

| File | Purpose |
|---|---|
| `client/src/mock/mockApi.js` | Offline demo login, role permissions, and mock API responses |
| `client/src/api/axios.js` | API service that routes requests to local mock data when `VITE_MOCK=true` |
| `client/src/mock/users.json` | 20 users with all 6 roles, 20 branches, CBS users |
| `client/src/mock/accounts.json` | 14 accounts with Finacle uppercase fields |
| `client/src/mock/sms.json` | 30 SMS messages with all statuses |
| `client/src/mock/alerts.json` | 15 channel alerts with events |
| `client/src/pages/Login.jsx` | Login page with demo role buttons + traditional login |

## ⚠️ Important Notes

- The demo-role buttons use local mock login in Vite development; no backend is required.
- Set `VITE_MOCK` in the same PowerShell window before starting Vite if you also want traditional username/password login to use local mock authentication.
- Mock mode handles demo login and local read data for role-scoped screens; it does not persist write operations.
- IT Support chat uses direct backend requests and is not available offline.
- Do not use real customer data while testing.

## 🛠️ Troubleshooting

### If mock data doesn't load:
1. Verify `$env:VITE_MOCK = "true"` in the same PowerShell window used to start Vite.
2. Restart Vite and open `http://localhost:5173/login`.

---
**Setup Complete** - Follow steps 1-4 above to start testing the frontend with mock data only!