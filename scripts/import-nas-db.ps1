$ErrorActionPreference = "Stop"

function Get-RequiredEnvironmentVariable([string]$name) {
    $value = [Environment]::GetEnvironmentVariable($name)
    if ([string]::IsNullOrWhiteSpace($value)) {
        throw "Required environment variable is missing: $name"
    }
    return $value
}

$project = "C:\Dev\새 폴더"
$nasRoot = "C:\Dev\elementary school\쌍령초 졸업앨범 nas 데이터\elementary_album"
$nasDb = Join-Path $nasRoot "db"
$work = Join-Path $project "work"
$backup = Join-Path $work ("local-elementary_album-backup-{0}.sql" -f (Get-Date -Format "yyyyMMdd-HHmmss"))
$dump = Join-Path $work "nas-elementary_album.sql"
$compose = Join-Path $work "nas-mariadb-import.compose.yaml"
$mysql = "C:\Program Files\MariaDB 10.3\bin\mysql.exe"
$mysqldump = "C:\Program Files\MariaDB 10.3\bin\mysqldump.exe"
$localDbUser = Get-RequiredEnvironmentVariable "DB_USERNAME"
$localDbPassword = Get-RequiredEnvironmentVariable "DB_PASSWORD"
$nasDbUser = Get-RequiredEnvironmentVariable "NAS_DB_USERNAME"
$nasDbPassword = Get-RequiredEnvironmentVariable "NAS_DB_PASSWORD"
$nasRootPassword = Get-RequiredEnvironmentVariable "NAS_DB_ROOT_PASSWORD"
$container = "elementary_album-mariadb"

if (-not (Test-Path -LiteralPath $mysql)) { throw "mysql.exe not found: $mysql" }
if (-not (Test-Path -LiteralPath $mysqldump)) { throw "mysqldump.exe not found: $mysqldump" }
if (-not (Test-Path -LiteralPath $nasDb)) { throw "NAS DB path not found: $nasDb" }
New-Item -ItemType Directory -Force $work | Out-Null

$env:NAS_DB_PATH = $nasDb.Replace('\', '/')
$composeContent = @'
services:
  mariadb:
    image: mariadb:10.11
    container_name: elementary_album-mariadb
    restart: "no"
    environment:
      MARIADB_DATABASE: elementary_album
      MARIADB_USER: ${NAS_DB_USERNAME:?NAS_DB_USERNAME is required}
      MARIADB_PASSWORD: ${NAS_DB_PASSWORD:?NAS_DB_PASSWORD is required}
      MARIADB_ROOT_PASSWORD: ${NAS_DB_ROOT_PASSWORD:?NAS_DB_ROOT_PASSWORD is required}
    volumes:
      - "${NAS_DB_PATH}:/var/lib/mysql"
    ports:
      - "3307:3306"
'@
$composeContent | Set-Content -LiteralPath $compose -Encoding utf8

Write-Host "[1/6] Starting NAS DB container on port 3307"
docker rm -f $container 2>$null | Out-Null
docker compose -f $compose up -d mariadb

Write-Host "[2/6] Waiting for NAS MariaDB"
$ready = $false
for ($i = 0; $i -lt 60; $i++) {
    docker exec -e "MYSQL_PWD=$nasRootPassword" $container mariadb-admin ping -uroot --silent 2>$null
    if ($LASTEXITCODE -eq 0) { $ready = $true; break }
    Start-Sleep -Seconds 2
}
if (-not $ready) { throw "NAS MariaDB did not become ready" }

$previousMySqlPassword = $env:MYSQL_PWD
try {
    $env:MYSQL_PWD = $localDbPassword

    Write-Host "[3/6] Backing up local DB: $backup"
    & $mysqldump -h 127.0.0.1 -P 3306 -u $localDbUser --single-transaction --routines --events elementary_album | Set-Content -LiteralPath $backup -Encoding utf8
    if ($LASTEXITCODE -ne 0) { throw "Local DB backup failed" }

    Write-Host "[4/6] Dumping NAS DB: $dump"
    docker exec -e "MYSQL_PWD=$nasRootPassword" $container sh -c "mariadb-dump -uroot --single-transaction --routines --events elementary_album > /tmp/nas-elementary_album.sql"
    if ($LASTEXITCODE -ne 0) { throw "NAS DB dump failed" }
    docker cp "${container}:/tmp/nas-elementary_album.sql" $dump
    if ($LASTEXITCODE -ne 0) { throw "NAS DB copy failed" }
    $dumpText = [System.IO.File]::ReadAllText($dump, [System.Text.Encoding]::UTF8)
    $dumpText = [System.Text.RegularExpressions.Regex]::Replace($dumpText, '^/\*M!999999\\-.*\r?\n', '')
    [System.IO.File]::WriteAllText($dump, $dumpText, (New-Object System.Text.UTF8Encoding($false)))

    Write-Host "[5/6] Recreating local DB"
    & $mysql -h 127.0.0.1 -P 3306 -u $localDbUser -e "DROP DATABASE IF EXISTS elementary_album; CREATE DATABASE elementary_album CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
    if ($LASTEXITCODE -ne 0) { throw "Local DB recreate failed. Backup: $backup" }

    Write-Host "[6/6] Importing NAS DB into local DB"
    $escapedDump = $dump.Replace('"', '\"')
    $cmdLine = "`"$mysql`" -h 127.0.0.1 -P 3306 -u `"$localDbUser`" elementary_album < `"$escapedDump`""
    cmd.exe /d /c $cmdLine
    if ($LASTEXITCODE -ne 0) { throw "Local DB import failed. Backup: $backup" }
}
finally {
    $env:MYSQL_PWD = $previousMySqlPassword
}

Write-Host "DONE. NAS DB imported into local DB. Backup: $backup"
