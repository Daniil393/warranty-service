param(
    [switch]$SkipBuild,
    [switch]$ShowWindows,
    [switch]$AskDbCredentials,
    [int]$StartupTimeoutSeconds = 120
)

[Console]::OutputEncoding = New-Object System.Text.UTF8Encoding($false)
$OutputEncoding = [Console]::OutputEncoding
$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$runDirectory = Join-Path $root ".run"
$logDirectory = Join-Path $runDirectory "logs"
$pidFile = Join-Path $runDirectory "local-services.json"
Set-Location $root

function Test-Port([int]$Port) {
    $client = New-Object System.Net.Sockets.TcpClient
    try {
        $connection = $client.ConnectAsync("localhost", $Port)
        if (-not $connection.Wait(1000)) { return $false }
        return $client.Connected
    } catch {
        return $false
    } finally {
        $client.Close()
    }
}

function Read-ProjectDatabaseLogin {
    $defaultUser = if ($env:DB_USERNAME) { $env:DB_USERNAME } else { 'warranty' }
    Write-Host "Введите данные PostgreSQL для баз проекта. Пароль скрыт и не записывается в файлы."
    $user = (Read-Host "Логин PostgreSQL (Enter для $defaultUser)").Trim()
    if (!$user) { $user = $defaultUser }
    $password = Read-Host "Пароль PostgreSQL для $user" -AsSecureString
    try {
        if (!$password.Length) { throw "Пароль не введён. Запуск отменён." }
        $env:DB_USERNAME = $user
        $env:DB_PASSWORD = [System.Net.NetworkCredential]::new($user, $password).Password
        $script:loginRequested = $true
    } finally {
        $password.Dispose()
    }
}

function Test-DatabaseLoginFailure([string]$Module) {
    $logs = Join-Path $logDirectory "$Module.*.log"
    return [bool](Select-String -Path $logs -SimpleMatch '28P01' -Quiet -ErrorAction SilentlyContinue)
}

function Wait-Service([string]$Name, [string]$Url) {
    Write-Host "Ожидание $Name..."
    $entry = $script:started | Where-Object { $_.Name -eq $Name }
    $deadline = (Get-Date).AddSeconds($StartupTimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        if (-not (Get-Process -Id $entry.ProcessId -ErrorAction SilentlyContinue)) {
            $logs = Join-Path $logDirectory "$($entry.Module).*.log"
            if (-not $ShowWindows -and (Test-DatabaseLoginFailure $entry.Module)) {
                Write-Host "PostgreSQL отклонил логин или пароль (28P01)." -ForegroundColor Yellow
                if ($entry.Module -eq 'customer-service' -and !$script:loginRequested -and $interactiveLogin) {
                    return 'RetryDatabaseLogin'
                }
                Write-Host "Проверьте данные подключения. Повторить без сборки: start-all.cmd -SkipBuild -AskDbCredentials"
                Write-Host "Если базы проекта ещё не настроены, используйте setup-local.cmd."
            } else {
                Write-Host "Процесс $Name завершился до запуска. Проверьте журналы $logs" -ForegroundColor Red
            }
            if ($script:started.Count -gt 1) {
                Write-Host "Перед повторным запуском остановите остальные сервисы командой stop-all.cmd."
            }
            exit 1
        }
        try {
            $headers = @{}
            if ($entry.Module -ne "api-gateway") { $headers["X-Internal-Token"] = $env:WARRANTY_INTERNAL_TOKEN }
            $response = Invoke-WebRequest -Uri $Url -Headers $headers -UseBasicParsing -TimeoutSec 5
            if ($response.StatusCode -eq 200) {
                Write-Host "$Name запущен."
                return
            }
        } catch {
        }
        Start-Sleep -Seconds 2
    }
    throw "$Name не запустился за $StartupTimeoutSeconds секунд. Проверьте журналы в $logDirectory."
}

function Test-LocalServicesRunning {
    if (-not (Test-Path $pidFile)) { return $false }
    try {
        $entries = Get-Content -Path $pidFile -Raw | ConvertFrom-Json
        if (@($entries).Count -ne 7) { return $false }
        foreach ($entry in $entries) {
            if ($entry.Module -eq "repair-service") {
                $port = if ($entry.Port) { [int]$entry.Port } else { 8084 }
                if (-not (Test-Port $port)) { return $false }
            }
            $processId = [int]$entry.ProcessId
            $process = Get-CimInstance Win32_Process -Filter "ProcessId = $processId" -ErrorAction SilentlyContinue
            if ($null -eq $process) { return $false }
            if ($process.CommandLine -notlike "*spring-boot:run -pl $($entry.Module)*") { return $false }
        }
        $response = Invoke-WebRequest -Uri "http://localhost:8080/login" -UseBasicParsing -TimeoutSec 5
        return $response.StatusCode -eq 200
    } catch {
        return $false
    }
}

$script:started = @()
function Save-StartedServices {
    New-Item -ItemType Directory -Path $runDirectory -Force | Out-Null
    $script:started | ConvertTo-Json | Set-Content -Path $pidFile -Encoding UTF8
}

function Start-Service([string]$Name, [string]$Module) {
    Write-Host "Запуск $Name..."
    $command = "cd /d `"$root`" && title $Name && mvnw.cmd spring-boot:run -pl $Module"
    if ($ShowWindows) {
        $process = Start-Process -FilePath "cmd.exe" -ArgumentList @("/k", $command) -PassThru
    } else {
        New-Item -ItemType Directory -Path $logDirectory -Force | Out-Null
        $outputLog = Join-Path $logDirectory "$Module.out.log"
        $errorLog = Join-Path $logDirectory "$Module.err.log"
        $process = Start-Process -FilePath "cmd.exe" -ArgumentList @("/c", $command) -WindowStyle Hidden `
            -RedirectStandardOutput $outputLog -RedirectStandardError $errorLog -PassThru
    }
    $script:started += [pscustomobject]@{
        Name = $Name
        Module = $Module
        ProcessId = $process.Id
    }
    if ($Module -eq "repair-service") {
        $script:started[-1] | Add-Member -NotePropertyName Port -NotePropertyValue $repairPort
    }
    Save-StartedServices
}

if (-not (Test-Port 5432)) {
    throw "PostgreSQL недоступен на localhost:5432. Запустите PostgreSQL и повторите команду."
}
if (-not (Test-Port 5672)) {
    throw "RabbitMQ недоступен на localhost:5672. Запустите RabbitMQ и повторите команду."
}

$occupied = @(8080..8083 + 8085,8086 | Where-Object { Test-Port $_ })
if ($occupied.Count -gt 0) {
    if ($occupied.Count -eq 6 -and (Test-LocalServicesRunning)) {
        Write-Host "Проект уже запущен: http://localhost:8080"
        Write-Host "Повторный запуск не требуется. Для остановки выполните stop-all.cmd"
        exit 0
    }
    throw "Порты $($occupied -join ', ') уже заняты. Выполните stop-all.cmd или остановите приложения, использующие эти порты."
}

# Keep the repair service and both REST clients on the same local port.
$repairPort = 8084
if (Test-Port $repairPort) {
    $repairPort = 8087..8099 | Where-Object { -not (Test-Port $_) } | Select-Object -First 1
    if (-not $repairPort) {
        throw "Для Repair Service нет свободного порта. Заняты 8084 и 8087-8099."
    }
    Write-Host "Порт 8084 занят. Repair Service будет использовать порт $repairPort."
}
$env:REPAIR_SERVICE_PORT = [string]$repairPort
$env:REPAIR_SERVICE_URL = "http://localhost:$repairPort"

$script:loginRequested = $false
$interactiveLogin = [Environment]::UserInteractive -and ![Console]::IsInputRedirected
if ($AskDbCredentials) {
    Read-ProjectDatabaseLogin
} elseif ($interactiveLogin -and !$ShowWindows -and !$env:DB_PASSWORD -and
          (Test-DatabaseLoginFailure 'customer-service')) {
    Write-Host "При прошлом запуске PostgreSQL отклонил данные входа." -ForegroundColor Yellow
    Read-ProjectDatabaseLogin
}

if (-not $SkipBuild) {
    Write-Host "Сборка модулей..."
    & .\mvnw.cmd install -DskipTests
    if ($LASTEXITCODE -ne 0) { throw "Maven-сборка завершилась с ошибкой." }
}

$env:WARRANTY_INTERNAL_TOKEN = [Guid]::NewGuid().ToString("N") + [Guid]::NewGuid().ToString("N")
Start-Service "Customer Service" "customer-service"
$result = Wait-Service "Customer Service" "http://localhost:8081/customers"
if ($result -eq 'RetryDatabaseLogin') {
    # Only the first service was started. Its process has already exited.
    $script:started = @()
    Read-ProjectDatabaseLogin
    Start-Service "Customer Service" "customer-service"
    Wait-Service "Customer Service" "http://localhost:8081/customers"
}

Start-Service "Warranty Service" "warranty-service"
Start-Service "Repair Service" "repair-service"
Wait-Service "Warranty Service" "http://localhost:8082/products"
Wait-Service "Repair Service" "$env:REPAIR_SERVICE_URL/engineers"

Start-Service "Document Service" "document-service"
Start-Service "Notification Service" "notification-service"
Start-Service "Claims Service" "claims-service"
Wait-Service "Document Service" "http://localhost:8086/documents"
Wait-Service "Notification Service" "http://localhost:8085/notifications"
Wait-Service "Claims Service" "http://localhost:8083/issue-types"

Start-Service "API Gateway" "api-gateway"
Wait-Service "API Gateway" "http://localhost:8080/login"

Write-Host ""
Write-Host "Все сервисы запущены: http://localhost:8080"
if (-not $ShowWindows) {
    Write-Host "Сервисы работают в скрытом режиме. Журналы: $logDirectory"
}
Write-Host "Для остановки выполните stop-all.cmd"
