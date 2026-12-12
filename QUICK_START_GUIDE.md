# Bunna Bank Customer 360 Portal - Quick Start Guide

## 🚀 Get Running in 30 Seconds

```powershell
# Step 1: Set mock mode
set VITE_MOCK=true

# Step 2: Start the dev server
npm run dev --prefix "C:\dev\Bunna-Bank-Customer-360-portal\client"

# Step 3: Wait for this output
# VITE v5.4.21  ready in ~2014 ms
# ➜  Local:   http://localhost:5174/

# Step 4: Open in browser
# http://localhost:5174/login
```

## 📱 What You'll See

The login page with:
- **Bunna Bank branding** (amber/gold theme)
- **6 role buttons**: SUPER_ADMIN, BRANCH_MANAGER, OFFICER, TELLER, COMPLIANCE, IT_ADMIN
- **Traditional login form** (username/password)
- **Import Excel/CSV** button
- **Demo credentials** display

## 🎯 Test These Features

### 1. Click Role Buttons
- Try all 6 roles - data changes per role
- Branch managers see only their branch (branch-101)
- SUPER_ADMIN sees all 200+ branches

### 2. Import Excel/CSV
- Click "Import Excel/CSV" button
- Select a CSV file with Finacle-format columns
- Supports: users, accounts, SMS messages, alerts, branches
- Data imports to mock state or Supabase

### 3. Navigate Dashboard
- Users management
- Accounts overview
- SMS Center
- Channel Alerts
- CBS Users
- Account Unlock Requests
- Reports
- Audit Logs

### 4. Switch Roles
- Logout/in with different role
- Verify data changes per role
- Branch scoping works correctly

## 🌐 Three Mode Options

### Mock Mode (Recommended for Testing)
```powershell
set VITE_MOCK=true
npm run dev --prefix "C:\dev\Bunna-Bank-Customer-360-portal\client"
```
- ✅ No backend needed
- ✅ Complete with seeded mock data
- ✅ All features work offline

### Supabase Mode (With PostgreSQL)
```powershell
set VITE_SUPABASE=true
set VITE_PUBLIC_SUPABASE_ANON_KEY=eyJhbGci...(your-key)
npm run dev --prefix "C:\dev\Bunna-Bank-Customer-360-portal\client"
```
- ✅ Real database integration
- ✅ Supabase authentication
- ✅ Excel CSV imports write to Supabase tables

### Spring Boot Mode (Default)
```powershell
# Clear mock/supabase variables
set VITE_MOCK=
set VITE_SUPABASE=

npm run dev --prefix "C:\dev\Bunna-Bank-Customer-360-portal\client"
```
- ✅ Connects to real Spring Boot backend
- ✅ Port 8080 API
- ✅ Full backend integration

## 📂 Key Files

| File | Purpose |
|------|---------|
| `client/src/api/axios.js` | API service - 3 mode support, CSV parser, branch utils |
| `client/src/pages/Login.jsx` | Login page - demo roles, import, Supabase mode |
| `client/package.json` | Dependencies - includes @supabase/supabase-js |
| `client/src/data/branchData.js` | 200+ branches with SOL IDs, names, regions |
| `client/src/mock/users.json` | 20 users with roles, branches, CBS data |
| `client/src/mock/accounts.json` | 14 accounts with Finacle format |
| `client/src/mock/sms.json` | 30 SMS messages with statuses |
| `client/src/mock/alerts.json` | 15 channel alerts with events |

## 🛠️ Troubleshooting

### If Vite Won't Start
```powershell
# Kill existing processes
taskkill /f /im node.exe 2>nul

# Clear cache
cd "C:\dev\Bunna-Bank-Customer-360-portal\client"
npm cache clean --force
rmdir /s /q node_modules
del package-lock.json

# Reinstall and start
npm install
set VITE_MOCK=true
npm run dev
```

### If Page Shows 500 Error
- ✅ Verify `VITE_MOCK=true` is set
- ✅ Check port 5174 is not occupied by another process
- ✅ Use `http://localhost:5174/login` (NOT `/src/pages/Login.jsx`)
- ✅ Refresh browser page

### If Excel Import Fails
- ✅ Use CSV format (not .xlsx/.xls directly - the parser supports CSV natively)
- ✅ Ensure CSV has proper headers: username, fullName, role, branchCode for users
- ✅ Check Finacle format: FORACID, CUST_ID, CLRBAL for accounts
- ✅ View console for detailed error messages

## 🎉 Success Criteria

All of these should work after following the quick start:

- [ ] Page loads at `http://localhost:5174/login` without errors
- [ ] All 6 role buttons are clickable and functional
- [ ] "Import Excel/CSV" button works (parses and imports data)
- [ ] Navigation to dashboard features works (Users, Accounts, SMS, etc.)
- [ ] Role switching changes data correctly (branch scoping)
- [ ] No JavaScript errors in browser console
- [ ] Mock data loads: 20 users, 14 accounts, 30 SMS, 15 alerts

## 📞 Need Help?

- Check `FINAL_SYSTEM_STATUS.md` for complete error fix log
- Check `CLIENT_ERROR_FIX_LOG.md` for detailed error resolutions
- Ensure `VITE_MOCK=true` is set before starting
- Use `http://localhost:5174/login` - not the source file path

---
**Status**: ✅ SYSTEM FULLY OPERATIONAL - ALL ERRORS RESOLVED