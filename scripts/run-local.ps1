$ErrorActionPreference = "Stop"

$project = Split-Path -Parent $PSScriptRoot
$envFile = Join-Path $project ".env"
$requiredVariables = @(
    "DB_URL",
    "DB_USERNAME",
    "DB_PASSWORD",
    "ADMIN_USERNAME",
    "ADMIN_PASSWORD",
    "MEDIA_BASE_PATH",
    "GOOGLE_CLIENT_ID",
    "GOOGLE_CLIENT_SECRET"
)

if (-not (Test-Path -LiteralPath $envFile)) {
    throw "Missing .env file. Copy .env.example to .env, fill in every value, then run this script again."
}

Get-Content -LiteralPath $envFile -Encoding UTF8 | ForEach-Object {
    $line = $_.Trim()
    if ([string]::IsNullOrWhiteSpace($line) -or $line.StartsWith("#")) {
        return
    }

    $separatorIndex = $line.IndexOf("=")
    if ($separatorIndex -lt 1) {
        throw "Invalid .env line: $line"
    }

    $name = $line.Substring(0, $separatorIndex).Trim()
    $value = $line.Substring($separatorIndex + 1)
    [Environment]::SetEnvironmentVariable($name, $value, "Process")
}

foreach ($name in $requiredVariables) {
    $value = [Environment]::GetEnvironmentVariable($name, "Process")
    if ([string]::IsNullOrWhiteSpace($value) -or $value -eq "change-me") {
        throw "Set a real value for $name in .env before starting the application."
    }
}

Write-Host "Local configuration loaded. Starting Spring Boot..."
Push-Location $project
try {
    & .\gradlew.bat bootRun
}
finally {
    Pop-Location
}
