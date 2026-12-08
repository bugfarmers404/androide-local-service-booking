$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
$envFile = Join-Path $repoRoot '.env'

if (-not (Test-Path -LiteralPath $envFile)) {
    throw 'Missing .env. Copy .env.example to .env, set its local passwords and JWT secret, then run this script again.'
}

foreach ($line in Get-Content -LiteralPath $envFile) {
    $entry = $line.Trim()
    if (-not $entry -or $entry.StartsWith('#')) { continue }
    $parts = $entry.Split('=', 2)
    if ($parts.Count -ne 2) { continue }
    $key = $parts[0].Trim()
    $value = $parts[1].Trim()
    if ($value.Length -ge 2 -and (($value.StartsWith('"') -and $value.EndsWith('"')) -or ($value.StartsWith("'") -and $value.EndsWith("'")))) {
        $value = $value.Substring(1, $value.Length - 2)
    }
    [Environment]::SetEnvironmentVariable($key, $value, 'Process')
}

if (-not $env:DATABASE_URL -or -not $env:DATABASE_USERNAME -or -not $env:DATABASE_PASSWORD) {
    throw '.env must define DATABASE_URL, DATABASE_USERNAME and DATABASE_PASSWORD.'
}
if (-not $env:JWT_SECRET -or $env:JWT_SECRET.Length -lt 32 -or $env:JWT_SECRET.StartsWith('replace-with-')) {
    throw 'Set JWT_SECRET in .env to a private random value with at least 32 characters.'
}
if ($env:DATABASE_PASSWORD.StartsWith('replace-with-')) {
    throw 'Replace the example database password in .env before starting the backend.'
}

Push-Location $repoRoot
try {
    & mvn spring-boot:run
    exit $LASTEXITCODE
}
finally {
    Pop-Location
}
