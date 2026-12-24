param([switch]$CheckOnly, [switch]$StartOnly)
$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = New-Object System.Text.UTF8Encoding($false)
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root
$psql = Get-ChildItem "$env:ProgramFiles\PostgreSQL\*\bin\psql.exe" -ErrorAction SilentlyContinue |
    Sort-Object { [int]$_.Directory.Parent.Name } -Descending | Select-Object -First 1 -ExpandProperty FullName
if (!$psql) { $psql = (Get-Command psql.exe -ErrorAction Stop).Source }
if (Test-Path "$env:ProgramFiles\Java\jdk-25\bin\javac.exe") {
    $env:JAVA_HOME = "$env:ProgramFiles\Java\jdk-25"
}
foreach ($port in 5432,5672) {
    $client = New-Object Net.Sockets.TcpClient
    try { $client.Connect('localhost',$port); Write-Host "localhost:$port доступен" }
    finally { $client.Dispose() }
}
& $psql --version
if ($CheckOnly) { return }
$local = @('-X','-h','localhost','-p','5432','-v','ON_ERROR_STOP=1')
if (-not $StartOnly) {
Write-Host 'Введите пароль администратора postgres, указанный при установке PostgreSQL.'
Write-Host 'Если пользователя warranty ещё нет, придумайте отдельный пароль для него и введите его дважды.'
& $psql @local -U postgres -d postgres -W -f "$PSScriptRoot\setup-databases.sql"
if ($LASTEXITCODE -ne 0) { throw 'Настройка PostgreSQL прервана. Проверьте сообщение выше.' }

}
function Read-LocalSecret([string]$Prompt) {
    $secret = Read-Host $Prompt -AsSecureString
    try {
        if (!$secret.Length) { throw 'Пароль не может быть пустым.' }
        return [Net.NetworkCredential]::new('', $secret).Password
    } finally { $secret.Dispose() }
}
$env:DB_USERNAME = 'warranty'
$env:DB_PASSWORD = Read-LocalSecret 'Пароль пользователя PostgreSQL warranty для запуска приложения'
$env:PGPASSWORD = $env:DB_PASSWORD
try {
    foreach ($db in 'customer_db','warranty_db','claims_db','repair_db','notification_db','document_db') {
        $ok = & $psql @local -U warranty -d $db -w -Atc "SELECT has_schema_privilege(current_user,'public','USAGE') AND has_schema_privilege(current_user,'public','CREATE')"
        if ($LASTEXITCODE -ne 0 -or $ok -ne 't') { throw "Нет доступа к $db или прав на схему public. Проверьте пароль и владельца базы. Права существующих баз не менялись." }
        $key = $db.ToUpperInvariant() + '_URL'
        [Environment]::SetEnvironmentVariable($key,"jdbc:postgresql://localhost:5432/$db",'Process')
    }
} finally { Remove-Item Env:PGPASSWORD -ErrorAction SilentlyContinue }
$env:RABBITMQ_HOST = 'localhost'
$env:RABBITMQ_PORT = '5672'
$env:RABBITMQ_USERNAME = (Read-Host 'Логин RabbitMQ (Enter для стандартной локальной пары guest/guest)').Trim()
if (!$env:RABBITMQ_USERNAME) {
    $env:RABBITMQ_USERNAME = 'guest'
    $env:RABBITMQ_PASSWORD = 'guest'
} else {
    $env:RABBITMQ_PASSWORD = Read-LocalSecret 'Пароль RabbitMQ'
}
& "$PSScriptRoot\start-local.ps1"


