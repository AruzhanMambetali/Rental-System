# Сброс пароля пользователя postgres на "postgres" для всех установленных серверов PostgreSQL.
# Запуск: PowerShell ОТ ИМЕНИ АДМИНИСТРАТОРА, в папке проекта:
#   powershell -ExecutionPolicy Bypass -File scripts\reset-postgres-password.ps1
#
# Как работает: временно разрешает вход без пароля (trust) в pg_hba.conf, задаёт новый пароль,
# затем возвращает pg_hba.conf как было (из резервной копии) и перезапускает службу.

$ErrorActionPreference = 'Stop'
$newPassword = 'postgres'

$principal = New-Object Security.Principal.WindowsPrincipal([Security.Principal.WindowsIdentity]::GetCurrent())
if (-not $principal.IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)) {
    Write-Host ''
    Write-Host '  Запустите PowerShell от имени администратора:' -ForegroundColor Red
    Write-Host '  Пуск -> PowerShell -> правой кнопкой -> "Запуск от имени администратора"'
    Write-Host ''
    exit 1
}

$services = Get-CimInstance Win32_Service | Where-Object { $_.Name -like 'postgresql*' }
if (-not $services) {
    Write-Host '  Служба PostgreSQL не найдена. Установите: winget install -e --id PostgreSQL.PostgreSQL.17' -ForegroundColor Red
    exit 1
}

foreach ($svc in $services) {
    $img = $svc.PathName
    $pgctl = [regex]::Match($img, '^"?([^"]*pg_ctl\.exe)').Groups[1].Value
    $dataDir = [regex]::Match($img, '-D\s+"([^"]+)"').Groups[1].Value
    if (-not $dataDir) { $dataDir = [regex]::Match($img, '-D\s+(\S+)').Groups[1].Value }
    if (-not $pgctl -or -not $dataDir) { Write-Host "  Пропускаю $($svc.Name): не понял пути"; continue }
    $psql = Join-Path (Split-Path $pgctl) 'psql.exe'
    $hba = Join-Path $dataDir 'pg_hba.conf'
    $conf = Join-Path $dataDir 'postgresql.conf'

    $port = 5432
    $m = Select-String -Path $conf -Pattern '^\s*port\s*=\s*(\d+)' | Select-Object -First 1
    if ($m) { $port = [int]$m.Matches[0].Groups[1].Value }

    Write-Host ''
    Write-Host "  Сервер $($svc.Name), порт $port, данные: $dataDir" -ForegroundColor Cyan

    $backup = "$hba.kyz-backup"
    Copy-Item $hba $backup -Force
    try {
        $lines = Get-Content $hba
        $lines = $lines | ForEach-Object {
            if ($_ -match '^\s*(local|host)') { $_ -replace '(scram-sha-256|md5|password|peer|ident)\s*$', 'trust' } else { $_ }
        }
        Set-Content -Path $hba -Value $lines -Encoding Ascii
        Restart-Service -Name $svc.Name -Force
        Start-Sleep -Seconds 3
        & $psql -w -U postgres -h 127.0.0.1 -p $port -d postgres -c "ALTER USER postgres WITH PASSWORD '$newPassword';"
        if ($LASTEXITCODE -ne 0) { throw "psql завершился с ошибкой ($LASTEXITCODE)" }
        Write-Host "  Пароль пользователя postgres на порту ${port}: $newPassword" -ForegroundColor Green
    }
    catch {
        Write-Host "  Ошибка: $_" -ForegroundColor Red
    }
    finally {
        Copy-Item $backup $hba -Force
        Remove-Item $backup -Force
        Restart-Service -Name $svc.Name -Force
    }
}

Write-Host ''
Write-Host '  Готово. Теперь в обычном окне: npm start' -ForegroundColor Green
Write-Host ''
