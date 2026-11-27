$ErrorActionPreference = 'Stop'
Push-Location (Split-Path $PSScriptRoot -Parent)
try {
    if (-not (Test-Path -LiteralPath '.env')) { Copy-Item -LiteralPath '.env.example' -Destination '.env' }
    docker compose up -d --build
    if ($LASTEXITCODE -ne 0) { throw 'Docker Compose gagal. Periksa Docker Desktop dan port 5173/18025.' }
    Write-Host 'EduSphere: http://localhost:5173'
    Write-Host 'Kotak email pengembangan: http://localhost:18025'
} finally { Pop-Location }
