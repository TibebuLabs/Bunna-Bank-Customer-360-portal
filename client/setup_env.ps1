# Bunna Bank Supabase Integration Setup
# Run this script in PowerShell to configure environment variables

# Enable Supabase mode
$env:VITE_SUPABASE = "true"

# Supabase project URL (the pooler endpoint)
$env:VITE_SUPABASE_URL = "https://aws-0-eu-west-1.pooler.supabase.com"

# Public Supabase anon key (NOT the PostgreSQL password!)
# This comes from Supabase Dashboard → Settings → API → Project API keys
# The PostgreSQL password Tibebu13d2144@ is for direct DB access, not the JS SDK
$env:VITE_PUBLIC_SUPABASE_ANON_KEY = "placeholder-anon-key-to-be-replaced-with-real-key"

# Also set the mock mode env var if needed (comment out if only using Supabase)
# $env:VITE_MOCK = "true"

# Display configured variables
Write-Host "=== Supabase Environment Configuration ===" -ForegroundColor Green
Write-Host "VITE_SUPABASE: $env:VITE_SUPABASE" -ForegroundColor Cyan
Write-Host "VITE_SUPABASE_URL: $env:VITE_SUPABASE_URL" -ForegroundColor Cyan
Write-Host "VITE_PUBLIC_SUPABASE_ANON_KEY: $env:VITE_PUBLIC_SUPABASE_ANON_KEY" -ForegroundColor Cyan
Write-Host "==========================================" -ForegroundColor Green

# Verify Vite will read these
Write-Host "Vite reads these from import.meta.env at build/runtime" -ForegroundColor Yellow
Write-Host "Make sure to replace 'placeholder-anon-key-to-be-replaced-with-real-key' with the actual anon key from Supabase dashboard" -ForegroundColor Yellow
Write-Host "Get the anon key from: https://supabase.com/dashboard/project/_settings/api" -ForegroundColor Yellow