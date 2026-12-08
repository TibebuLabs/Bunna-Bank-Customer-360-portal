$ErrorActionPreference = "Stop"

$envFile = Join-Path (Split-Path -Parent $PSScriptRoot) ".env"
if (-not (Test-Path -LiteralPath $envFile)) {
    throw "Missing $envFile. Copy .env.example to .env and configure it first."
}

foreach ($line in Get-Content -LiteralPath $envFile) {
    if ($line -match '^\s*#' -or $line -notmatch '^\s*([A-Za-z_][A-Za-z0-9_]*)\s*=(.*)$') {
        continue
    }

    $name = $Matches[1]
    $value = $Matches[2].Trim()
    if ($value.Length -ge 2 -and $value.StartsWith('"') -and $value.EndsWith('"')) {
        $value = $value.Substring(1, $value.Length - 2)
    } elseif ($value.Length -ge 2 -and $value.StartsWith("'") -and $value.EndsWith("'")) {
        $value = $value.Substring(1, $value.Length - 2)
    }

    Set-Item -Path "Env:$name" -Value $value
}

$requiredSettings = @(
    "DATABASE_URL",
    "DB_USER",
    "DB_PASSWORD",
    "JWT_SECRET",
    "SMS_INBOUND_TOKEN",
    "SMS_CALLBACK_TOKEN",
    "SMS_PROVIDER",
    "ALERT_WEBHOOK_TOKEN"
)
$missingSettings = @(
    $requiredSettings | Where-Object {
        $value = [Environment]::GetEnvironmentVariable($_)
        [string]::IsNullOrWhiteSpace($value) -or $value -match 'YOUR_|replace-with|<|>'
    }
)

if ($missingSettings.Count -gt 0) {
    throw "Configure these values in the root .env file before starting the API: $($missingSettings -join ', ')"
}

if (-not $env:JAVA_HOME) {
    $javaCommand = Get-Command java -ErrorAction SilentlyContinue
    if (-not $javaCommand) {
        throw "Java 25 is required. Install it or set JAVA_HOME before running this script."
    }
    $javaBin = Split-Path -Parent $javaCommand.Source
    $env:JAVA_HOME = Split-Path -Parent $javaBin
}

Set-Location $PSScriptRoot
& .\mvnw.cmd spring-boot:run
exit $LASTEXITCODE
