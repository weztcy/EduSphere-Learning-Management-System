$ErrorActionPreference = 'Stop'
Push-Location (Split-Path $PSScriptRoot -Parent)
try {
    $stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
    $destination = Join-Path (Get-Location) "backups\$stamp"
    New-Item -ItemType Directory -Force -Path $destination | Out-Null
    docker compose exec -T db pg_dump -U edusphere -d edusphere -Fc -f /tmp/edusphere.dump
    if ($LASTEXITCODE -ne 0) { throw 'Backup PostgreSQL gagal.' }
    docker compose cp db:/tmp/edusphere.dump (Join-Path $destination 'database.dump')
    if ($LASTEXITCODE -ne 0) { throw 'Penyalinan backup database gagal.' }
    docker compose exec -T backend tar -czf /tmp/edusphere-files.tar.gz -C /app/data files
    if ($LASTEXITCODE -ne 0) { throw 'Backup berkas gagal.' }
    docker compose cp backend:/tmp/edusphere-files.tar.gz (Join-Path $destination 'files.tar.gz')
    if ($LASTEXITCODE -ne 0) { throw 'Penyalinan backup berkas gagal.' }
    Write-Host "Backup tersimpan: $destination"
} finally { Pop-Location }
