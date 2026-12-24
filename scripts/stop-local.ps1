[Console]::OutputEncoding = New-Object System.Text.UTF8Encoding($false)
$OutputEncoding = [Console]::OutputEncoding
$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$pidFile = Join-Path $root ".run\local-services.json"

if (-not (Test-Path $pidFile)) {
    Write-Host "Файл запущенных сервисов не найден. Возможно, они уже остановлены."
    exit 0
}

$entries = Get-Content -Path $pidFile -Raw | ConvertFrom-Json
foreach ($entry in $entries) {
    $processId = [int]$entry.ProcessId
    $process = Get-CimInstance Win32_Process -Filter "ProcessId = $processId" -ErrorAction SilentlyContinue
    if ($null -eq $process) {
        Write-Host "$($entry.Name) уже остановлен."
        continue
    }
    if ($process.CommandLine -notlike "*spring-boot:run -pl $($entry.Module)*") {
        Write-Warning "Процесс $processId не похож на $($entry.Name) и не будет остановлен."
        continue
    }
    Write-Host "Остановка $($entry.Name)..."
    & taskkill.exe /PID $processId /T /F | Out-Null
}

Remove-Item -Path $pidFile -Force
Write-Host "Запущенные скриптом сервисы остановлены."
