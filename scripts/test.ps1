$ErrorActionPreference = 'Stop'
Push-Location (Split-Path $PSScriptRoot -Parent)
try {
    docker compose up -d db mail
    if ($LASTEXITCODE -ne 0) { throw 'Database/mail belum tersedia.' }
    docker compose exec -T db sh -c 'psql -U edusphere -tAc "SELECT datname FROM pg_database" | grep -qx edusphere_test || createdb -U edusphere edusphere_test'
    if ($LASTEXITCODE -ne 0) { throw 'Tidak dapat menyiapkan database test.' }
    docker compose --profile test run --rm tests
    if ($LASTEXITCODE -ne 0) { throw 'Pengujian gagal. Lihat backend/target/surefire-reports.' }
} finally { Pop-Location }
