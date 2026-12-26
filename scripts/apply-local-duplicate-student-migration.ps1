$ErrorActionPreference = 'Stop'

$project = Split-Path -Parent $PSScriptRoot
$envFile = Join-Path $project '.env'
$mysql = 'C:\Program Files\MariaDB 10.3\bin\mysql.exe'
$dump = 'C:\Program Files\MariaDB 10.3\bin\mysqldump.exe'

if (-not (Test-Path -LiteralPath $envFile)) { throw 'Local .env was not found.' }
if (-not (Test-Path -LiteralPath $mysql) -or -not (Test-Path -LiteralPath $dump)) {
    throw 'Local MariaDB 10.3 client tools were not found.'
}

$settings = @{}
Get-Content -LiteralPath $envFile -Encoding UTF8 | ForEach-Object {
    $line = $_.Trim()
    if ($line -and -not $line.StartsWith('#')) {
        $separator = $line.IndexOf('=')
        if ($separator -gt 0) {
            $key = $line.Substring(0, $separator).Trim()
            if ($key -in @('DB_URL', 'DB_USERNAME', 'DB_PASSWORD')) {
                $settings[$key] = $line.Substring($separator + 1)
            }
        }
    }
}

$url = $settings['DB_URL']
if ($url -notmatch '^jdbc:mariadb://(127\.0\.0\.1|localhost):([0-9]+)/elementary_album(?:\?.*)?$') {
    throw 'Only the local elementary_album database at localhost is supported by this migration.'
}
$dbHost = $Matches[1]
$dbPort = $Matches[2]
if (-not $settings['DB_USERNAME'] -or -not $settings['DB_PASSWORD']) {
    throw 'DB_USERNAME and DB_PASSWORD must be set in .env.'
}

$env:MYSQL_PWD = $settings['DB_PASSWORD']
try {
    $commonArgs = @("--host=$dbHost", "--port=$dbPort",
                    "--user=$($settings['DB_USERNAME'])", '--default-character-set=utf8mb4')
    $indexQuery = "SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA='elementary_album' AND TABLE_NAME='student' AND INDEX_NAME='uk_student_classroom_name'"
    $indexCount = & $mysql @commonArgs --batch --skip-column-names --execute=$indexQuery elementary_album
    if ($LASTEXITCODE -ne 0) { throw 'Could not inspect the student table index.' }
    if ([int]$indexCount -eq 0) {
        Write-Host 'Duplicate student names are already allowed; no schema change was needed.'
        exit 0
    }

    $backupDir = Join-Path $project 'work'
    New-Item -ItemType Directory -Path $backupDir -Force | Out-Null
    $backup = Join-Path $backupDir ('elementary_album-before-name-index-' + (Get-Date -Format 'yyyyMMdd-HHmmss') + '.sql')
    & $dump @commonArgs --single-transaction --result-file=$backup elementary_album
    if ($LASTEXITCODE -ne 0 -or -not (Test-Path -LiteralPath $backup) -or (Get-Item -LiteralPath $backup).Length -eq 0) {
        throw 'Backup failed; the database schema was not changed.'
    }

    $fkIndexQuery = "SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA='elementary_album' AND TABLE_NAME='student' AND INDEX_NAME='idx_student_classroom_id'"
    $fkIndexCount = & $mysql @commonArgs --batch --skip-column-names --execute=$fkIndexQuery elementary_album
    if ($LASTEXITCODE -ne 0) { throw "Could not inspect the classroom foreign key index. Backup: $backup" }
    if ([int]$fkIndexCount -eq 0) {
        & $mysql @commonArgs --execute='ALTER TABLE student ADD INDEX idx_student_classroom_id (classroom_id)' elementary_album
        if ($LASTEXITCODE -ne 0) { throw "Could not add the classroom foreign key index. Backup: $backup" }
    }

    & $mysql @commonArgs --execute='ALTER TABLE student DROP INDEX uk_student_classroom_name' elementary_album
    if ($LASTEXITCODE -ne 0) { throw "Index change failed. Backup: $backup" }

    $indexCount = & $mysql @commonArgs --batch --skip-column-names --execute=$indexQuery elementary_album
    if ($LASTEXITCODE -ne 0 -or [int]$indexCount -ne 0) {
        throw "Index removal could not be verified. Backup: $backup"
    }
    Write-Host "Local student name constraint removed. Backup: $backup"
}
finally {
    Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
}
