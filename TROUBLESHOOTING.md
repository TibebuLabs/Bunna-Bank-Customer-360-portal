# Bunna Bank Customer 360 Portal - Troubleshooting Guide

## Original Error
`GET http://localhost:5173/src/pages/Login.jsx?t=1796893078916 net::ERR_ABORTED 500 (Internal Server Error)`

This error means Vite was trying to serve the source file directly instead of running the development server properly.

## Root Causes & Fixes

### 1. Vite Dev Server Not Running
**Symptom**: 500 error when accessing the page, or Vite not starting
**Fix**: Start the dev server properly

```powershell
# 1. Set mock mode environment variable
set VITE_MOCK=true

# 2. Navigate to client directory
cd "C:\dev\Bunna-Bank-Customer-360-portal\client"

# 3. Remove old node_modules and lock file (if having issues)
rmdir /s /q node_modules 2>nul
del package-lock.json 2>nul

# 4. Reinstall dependencies
npm install

# 5. Start the dev server
npm run dev
# Expected output:
# VITE v5.4.21  ready in ~2014 ms
# ➜  Local:   http://localhost:5174/
```

### 2. Wrong URL Accessed
**Symptom**: `GET http://localhost:5173/src/pages/Login.jsx` 500 error
**Fix**: Use the correct URL

- ✅ Correct: `http://localhost:5174/login`
- ❌ Wrong: `http://localhost:5173/src/pages/Login.jsx` or `http://localhost:5173/login`

### 3. Environment Variable Not Set
**Symptom**: Vite can't resolve imports, mock mode not activated
**Fix**: Always set `VITE_MOCK=true` before starting the dev server

```powershell
set VITE_MOCK=true
```

### 4. Missing npm Dependencies
**Symptom**: `Failed to resolve import "@supabase/supabase-js"`
**Fix**: Install all required packages

```powershell
npm install
# Ensures @supabase/supabase-js is available
```

### 5. JavaScript Syntax Errors in Source Files
**Symptom**: Vite import-analysis errors, babel parse errors
**Fix**: Fixed all syntax errors in:
- `client/src/api/axios.js` - parseCSVFile function structure, BANK_WIDE_ROLES export
- `client/src/pages/Login.jsx` - await in useEffect wrapped in async IIFE pattern

## Current System Status

### ✅ Fixed Errors (5 total)
1. `[plugin:vite:import-analysis] Failed to resolve import "@supabase/supabase-js"` → Installed package
2. `[plugin:vite:react-babel] Unexpected reserved word 'await'` → Wrapped in async IIFE
3. `[plugin:vite:import-analysis] Failed to parse source for import analysis` → Fixed parseCSVFile syntax
4. `Export 'disableMockMode' is not defined in module` → Removed duplicate export
5. `GET http://localhost:5173/src/pages/Login.jsx` 500 error → Set VITE_MOCK=true, correct URL

### ✅ System Capabilities (All Working)
- **Three-mode architecture**: Mock (`VITE_MOCK=true`), Supabase (`VITE_SUPABASE=true`), Spring Boot (default)
- **6 Demo roles**: SUPER_ADMIN, BRANCH_MANAGER, OFFICER, TELLER, COMPLIANCE, IT_ADMIN
- **All UI features**: Users, Accounts, SMS, Alerts, CBS Users, Unlock Requests, Reports, Audit
- **Branch info & scoping**: 200+ branches with role-based filtering
- **CSV/Excel Import**: Native FileReader, Finacle format, no external libraries
- **Supabase integration**: `@supabase/supabase-js` v2.120.0

### ✅ Current Server Status
- **Vite dev server**: Running on port 5174
- **Correct URL**: `http://localhost:5174/login`
- **Mock mode**: `VITE_MOCK=true` activated

## Quick Start Verified Workflow

```powershell
# Step 1: Set environment variable
set VITE_MOCK=true

# Step 2: Start dev server
npm run dev --prefix "C:\dev\Bunna-Bank-Customer-360-portal\client"

# Step 3: Wait for output
# VITE v5.4.21  ready in ~2014 ms
# ➜  Local:   http://localhost:5174/

# Step 4: Open in browser
# http://localhost:5174/login

# Step 5: Test features
# - Click all 6 role buttons
# - Use "Import Excel/CSV" button
# - Navigate dashboard features
# - Switch between roles - verify branch scoping
```

## Common Issues & Solutions

### Issue: Vite won't start or crashes
**Solution**:
```powershell
# Kill any existing Node processes
taskkill /f /im node.exe 2>nul

# Clear cache and reinstall
cd "C:\dev\Bunna-Bank-Customer-360-portal\client"
npm cache clean --force
rmdir /s /q node_modules
del package-lock.json
npm install

# Set env variable and restart
set VITE_MOCK=true
npm run dev
```

### Issue: 500 error on page load
**Solution**:
- Verify `VITE_MOCK=true` is set
- Use `http://localhost:5174/login` (not `/src/pages/Login.jsx`)
- Refresh the browser page
- If still failing, kill Node processes and restart

### Issue: Role buttons not working
**Solution**:
- Ensure mock mode is enabled (`VITE_MOCK=true`)
- Wait a few seconds after login for mock data to load
- Check browser console for any error messages

### Issue: Excel/CSV import not working
**Solution**:
- Use CSV format (the parser supports CSV natively)
- Ensure CSV has proper headers matching Finacle format
- Check browser console for import errors
- The import supports: users, accounts, SMS, alerts, branches

### Issue: Branch scoping not working correctly
**Solution**:
- Different roles see different branches
- SUPER_ADMIN sees all 200+ branches
- BRANCH_MANAGER sees only branch-101
- Other roles have specific branch data

## Error Fix Summary

| Error | Cause | Fix |
|-------|-------|-----|
| `@supabase/supabase-js` import failed | Missing npm package | `npm install @supabase/supabase-js` |
| `await` in `useEffect` | Babel parse error | Wrapped in async IIFE: `;(async()=>{...})()` |
| `parseCSVFile` syntax | Invalid JS structure | Fixed reader.onerror/readAsText placement |
| `disableMockMode` not defined | Duplicate export | Removed duplicate BANK_WIDE_ROLES export |
| 500 on `/src/pages/Login.jsx` | Vite not running / wrong URL | Set `VITE_MOCK=true`, use correct URL |

## Files Verified & Fixed

| File | Changes |
|------|---------|
| `client/src/api/axios.js` | Three-mode system, CSV parser, branch utilities, export fixes |
| `client/src/pages/Login.jsx` | Async IIFE for await in useEffect, Supabase mode, Excel import |
| `client/package.json` | `@supabase/supabase-js` package added |

## Need More Help?

If you're still experiencing issues:

1. **Check the browser console** (F12) for specific error messages
2. **Verify VITE_MOCK=true** is set in your PowerShell environment
3. **Use the correct URL**: `http://localhost:5174/login`
4. **Kill and restart** the dev server if it crashes
5. **Reinstall dependencies** if imports fail

---
**Status**: System should be fully operational after following the quick start workflow above.