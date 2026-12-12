# Bunna Bank Customer 360 Portal - Connect to Real Backend

## Switching from Mock Mode to Real Backend Mode

### **Current Situation**
Your system was working with mock mode (`VITE_MOCK=true`), but now you want to connect to a real backend. The "white page" issue is typically caused by incorrect configuration or the dev server needing a restart.

### **Step 1: Set the Correct Environment Variables**

To connect to a real Spring Boot backend (default mode) or Supabase:

```powershell
# For Spring Boot backend (default - no env vars needed if backend is running)
# Just clear the mock mode variable:
set VITE_MOCK=

# OR for Supabase mode:
set VITE_SUPABASE=true
set VITE_PUBLIC_SUPABASE_ANON_KEY=eyJhbGci...(your-anon-key-from-supabase-dashboard)
```

### **Step 2: Restart the Dev Server**

After changing environment variables, you must restart the Vite dev server:

```powershell
# Kill any running Node processes
taskkill /f /im node.exe 2>nul

# Navigate to client directory
cd "C:\dev\Bunna-Bank-Customer-360-portal\client"

# Remove old cache and reinstall (if needed)
npm cache clean --force
rmdir /s node_modules 2>nul
del package-lock.json 2>nul
npm install

# Start the dev server with REAL mode
set VITE_MOCK=false  # or simply don't set VITE_MOCK=true
npm run dev
```

### **Step 3: Open the Correct URL**

```powershell
# Open browser to:
http://localhost:5174/login
```

### **Step 4: Troubleshooting White Page**

If you see a white page after switching to real backend mode:

**Cause 1: Backend not running**
- Ensure your Spring Boot backend is running on port 8080
- Or ensure Supabase project is properly configured

**Cause 2: Environment variables not set correctly**
- Verify `VITE_MOCK=false` is set (or not set at all for default mode)
- Verify `VITE_API_URL` points to your backend if not on default port 8080

**Cause 3: Cached Vite module**
- Clear Vite cache: `rmdir /s node_modules & del package-lock.json`
- Restart dev server completely

**Cause 4: API endpoint not found**
- Ensure your backend has the `/api/auth/login` endpoint
- Ensure CORS is configured correctly
- Check browser console (F12) for specific error messages

### **Step 5: Verifying Real Backend Connection**

To verify your system is connecting to the real backend:

1. Check browser console for messages like "Network error - Spring Boot backend may be down" (if backend is down) or normal operations
2. Try logging in with real credentials
3. Check that data persists (comes from the real backend, not mock data)

### **Backend Configuration Requirements**

**For Spring Boot Backend:**
- Running on port 8080 (default) or configure `VITE_API_URL`
- Has `/api/auth/login` POST endpoint
- Has user management endpoints
- CORS configured to allow `http://localhost:5174`

**For Supabase Backend:**
- `VITE_SUPABASE=true` set
- `VITE_PUBLIC_SUPABASE_ANON_KEY` set from Supabase Dashboard → Settings → API
- Supabase project is active and accessible
- Tables: users, accounts, sms_messages, channel_alerts created

### **Quick Commands Summary**

```powershell
# For Mock Mode (frontend-only, no backend):
set VITE_MOCK=true
cd "C:\dev\Bunna-Bank-Customer-360-portal\client"
npm run dev
# Open: http://localhost:5174/login

# For Spring Boot Backend (default):
# Just clear mock mode:
set VITE_MOCK=
cd "C:\dev\Bunna-Bank-Customer-360-portal\client"
npm run dev
# Open: http://localhost:5174/login
# Backend must be running on port 8080

# For Supabase Backend:
set VITE_SUPABASE=true
set VITE_PUBLIC_SUPABASE_ANON_KEY=your-key-here
cd "C:\dev\Bunna-Bank-Customer-360-portal\client"
npm run dev
# Open: http://localhost:5174/login
```

### **Common White Page Fixes**

| Issue | Fix |
|-------|-----|
| White page on startup | Restart dev server after changing env vars |
| "Cannot reach the API" | Ensure backend is running, check VITE_MOCK setting |
| "Cannot reach Supabase" | Verify Supabase anon key is correct |
| Features not working | Check browser console (F12) for specific errors |
| Role buttons not working | Ensure mock mode is properly set/unset |

### **Need More Help?**

1. Check browser console (F12) → Network tab for API calls
2. Check browser console → Console tab for error messages
3. Verify environment variables are set correctly
4. Ensure the correct dev server is running
5. Try the opposite mock mode setting (if on mock, try real backend and vice versa)