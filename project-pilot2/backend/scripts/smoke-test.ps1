param(
  [string]$BaseUrl = 'http://127.0.0.1:8080',
  [switch]$SkipBackendStart
)

$ErrorActionPreference = 'Stop'

function Write-Step([string]$name, [string]$status, [string]$detail) {
  $script:Steps += [pscustomobject]@{
    name = $name
    status = $status
    detail = $detail
  }
}

function Assert-OkEnvelope($resp, [string]$stepName) {
  if ($null -eq $resp) {
    throw "Step '$stepName' got null response"
  }
  if ($resp.code -ne 200) {
    $msg = $resp.message
    throw "Step '$stepName' failed: code=$($resp.code), message=$msg"
  }
}

function Invoke-ApiJson([string]$method, [string]$path, $body, $headers) {
  $uri = "${BaseUrl}${path}"
  $params = @{
    Method = $method
    Uri = $uri
    Headers = $headers
  }
  if ($null -ne $body) {
    $json = ($body | ConvertTo-Json -Depth 20)
    $params['ContentType'] = 'application/json; charset=utf-8'
    $params['Body'] = [System.Text.Encoding]::UTF8.GetBytes($json)
  }
  return Invoke-RestMethod @params
}

function Get-HttpErrorDetail($err) {
  try {
    $ex = $err.Exception
    $resp = $ex.Response
    if ($null -eq $resp) {
      return $ex.Message
    }
    $status = [int]$resp.StatusCode
    $reader = New-Object System.IO.StreamReader($resp.GetResponseStream())
    $body = $reader.ReadToEnd()
    if ($null -ne $body -and $body.Length -gt 800) {
      $body = $body.Substring(0, 800) + '...'
    }
    return "HTTP ${status}: ${body}"
  } catch {
    return $err.Exception.Message
  }
}

function Wait-Port([int]$port, [int]$timeoutSeconds = 60) {
  $deadline = (Get-Date).AddSeconds($timeoutSeconds)
  while ((Get-Date) -lt $deadline) {
    try {
      $client = New-Object System.Net.Sockets.TcpClient
      $iar = $client.BeginConnect('127.0.0.1', $port, $null, $null)
      if ($iar.AsyncWaitHandle.WaitOne(500)) {
        $client.EndConnect($iar)
        $client.Close()
        return
      }
      $client.Close()
    } catch {
      # ignore
    }
    Start-Sleep -Milliseconds 500
  }
  throw "Timed out waiting for port $port"
}

function Get-HttpStatusCode([string]$method, [string]$path, $headers) {
  $uri = "${BaseUrl}${path}"
  try {
    $params = @{ Method = $method; Uri = $uri }
    if ($headers) { $params['Headers'] = $headers }
    if ($PSVersionTable.PSVersion.Major -lt 6) { $params['UseBasicParsing'] = $true }
    $resp = Invoke-WebRequest @params
    return [int]$resp.StatusCode
  } catch {
    try {
      return [int]$_.Exception.Response.StatusCode
    } catch {
      throw "HTTP request failed for ${path}: $($_.Exception.Message)"
    }
  }
}

function Assert-HttpStatus([string]$method, [string]$path, [int[]]$expectedStatusCodes, $headers, [string]$stepName) {
  $status = Get-HttpStatusCode -method $method -path $path -headers $headers
  if ($expectedStatusCodes -notcontains $status) {
    throw "Step '$stepName' failed: expected status $($expectedStatusCodes -join '/'), got ${status}"
  }
  return $status
}

function Test-IsBlank([string]$value) {
  return [string]::IsNullOrWhiteSpace($value)
}

function Get-CommandPathOrNull([string]$commandName) {
  try {
    return (Get-Command $commandName -ErrorAction Stop).Source
  } catch {
    return $null
  }
}

function Resolve-JdbcMySqlUrl([string]$dbUrl) {
  if (Test-IsBlank $dbUrl) {
    return $null
  }

  $pattern = '^jdbc:mysql://(?:(?<username>[^:@/?#]+)(?::(?<password>[^@/?#]*))?@)?(?<host>\[[^\]]+\]|[^:/?#]+)(?::(?<port>\d+))?/(?<database>[^?;#]+)'
  if ($dbUrl -notmatch $pattern) {
    return $null
  }

  $dbHostValue = $Matches['host']
  if ($dbHostValue.StartsWith('[') -and $dbHostValue.EndsWith(']')) {
    $dbHostValue = $dbHostValue.Substring(1, $dbHostValue.Length - 2)
  }

  return [pscustomobject]@{
    Host = $dbHostValue
    Port = if ($Matches['port']) { $Matches['port'] } else { '3306' }
    DatabaseName = $Matches['database']
    Username = $Matches['username']
    Password = $Matches['password']
  }
}

function Initialize-SmokeDbEnvironment() {
  $parsedDbUrl = Resolve-JdbcMySqlUrl -dbUrl $env:DB_URL

  if ((Test-IsBlank $env:DB_HOST) -and $parsedDbUrl) {
    $env:DB_HOST = $parsedDbUrl.Host
  }
  if ((Test-IsBlank $env:DB_PORT) -and $parsedDbUrl) {
    $env:DB_PORT = $parsedDbUrl.Port
  }
  if ((Test-IsBlank $env:DB_USERNAME) -and $parsedDbUrl -and -not (Test-IsBlank $parsedDbUrl.Username)) {
    $env:DB_USERNAME = $parsedDbUrl.Username
  }
  if ($null -eq $env:DB_PASSWORD -and $parsedDbUrl -and $null -ne $parsedDbUrl.Password) {
    $env:DB_PASSWORD = $parsedDbUrl.Password
  }

  $databaseName = $env:DB_NAME
  if (Test-IsBlank $databaseName) {
    $databaseName = $env:DB_DATABASE
  }
  if ((Test-IsBlank $databaseName) -and $parsedDbUrl) {
    $databaseName = $parsedDbUrl.DatabaseName
  }

  return [pscustomobject]@{
    ParsedDbUrl = $parsedDbUrl
    DatabaseName = $databaseName
  }
}

function Assert-MysqlInvocationReady([string]$databaseName) {
  if (-not $script:MySqlCliPath) {
    $script:MySqlCliPath = Get-CommandPathOrNull -commandName 'mysql'
  }
  if (-not $script:MySqlCliPath) {
    throw "mysql CLI not found in PATH"
  }
  if (Test-IsBlank $env:DB_HOST) {
    throw "Missing DB_HOST (or an equivalent DB_URL that can be parsed)"
  }
  if (Test-IsBlank $env:DB_PORT) {
    throw "Missing DB_PORT (or an equivalent DB_URL that can be parsed)"
  }
  if (Test-IsBlank $env:DB_USERNAME) {
    throw "Missing DB_USERNAME"
  }
  if (Test-IsBlank $databaseName) {
    throw "Missing databaseName (set DB_NAME/DB_DATABASE or use a parseable DB_URL)"
  }
}

function Invoke-MysqlQuery([string]$databaseName, [string]$sql) {
  if (Test-IsBlank $sql) {
    throw "SQL query is empty"
  }

  Assert-MysqlInvocationReady -databaseName $databaseName
  $env:MYSQL_PWD = if ($null -ne $env:DB_PASSWORD) { $env:DB_PASSWORD } else { '' }
  $output = & $script:MySqlCliPath '--default-character-set=utf8mb4' '-h' $env:DB_HOST '-P' $env:DB_PORT '-u' $env:DB_USERNAME '-D' $databaseName '--protocol=tcp' '-N' '-s' '-e' $sql 2>&1
  if ($LASTEXITCODE -ne 0) {
    $detail = (($output | Select-Object -First 5) -join [Environment]::NewLine).Trim()
    if (Test-IsBlank $detail) {
      $detail = 'no output'
    }
    throw "mysql query failed (exitcode=$LASTEXITCODE): $detail"
  }
  return @($output)
}

function Assert-MigrationPreflight([string]$databaseName, [string[]]$sqlFiles, $dbInfo) {
  $existingSqlFiles = @($sqlFiles | Where-Object { Test-Path $_ })
  if ($existingSqlFiles.Count -eq 0) {
    Write-Step 'db.preflight' 'skip' 'no migration files found'
    return
  }

  $issues = @()
  $script:MySqlCliPath = Get-CommandPathOrNull -commandName 'mysql'
  if (-not $script:MySqlCliPath) {
    $issues += 'mysql CLI is not available in PATH'
  }
  if (Test-IsBlank $env:DB_HOST) {
    $issues += 'DB_HOST is missing and could not be derived from DB_URL'
  }
  if (Test-IsBlank $env:DB_PORT) {
    $issues += 'DB_PORT is missing and could not be derived from DB_URL'
  }
  if (Test-IsBlank $env:DB_USERNAME) {
    $issues += 'DB_USERNAME is missing'
  }
  if (Test-IsBlank $databaseName) {
    $issues += 'database name is missing (set DB_NAME/DB_DATABASE or use a parseable DB_URL)'
  }
  if ((-not $dbInfo.ParsedDbUrl) -and (-not (Test-IsBlank $env:DB_URL)) -and ((Test-IsBlank $env:DB_HOST) -or (Test-IsBlank $env:DB_PORT) -or (Test-IsBlank $databaseName))) {
    $issues += 'DB_URL is not a parseable jdbc:mysql://... value'
  }

  if ($issues.Count -gt 0) {
    throw (
      'Smoke migration preflight failed: ' +
      ($issues -join '; ') +
      '. If you only provide DB_URL, use jdbc:mysql://host:port/dbName?... and make sure mysql CLI is available.'
    )
  }

  Write-Step 'db.preflight' 'ok' "mysql=$script:MySqlCliPath; host=$($env:DB_HOST); port=$($env:DB_PORT); db=$databaseName"
}

function Invoke-MysqlFile([string]$sqlFilePath, [string]$databaseName) {
  if (-not (Test-Path $sqlFilePath)) {
    throw "SQL file not found: $sqlFilePath"
  }
  Assert-MysqlInvocationReady -databaseName $databaseName

  $sqlFullPath = (Resolve-Path $sqlFilePath).Path
  $env:MYSQL_PWD = if ($null -ne $env:DB_PASSWORD) { $env:DB_PASSWORD } else { '' }
  $cmd = "`"$script:MySqlCliPath`" --default-character-set=utf8mb4 -h `"$($env:DB_HOST)`" -P `"$($env:DB_PORT)`" -u `"$($env:DB_USERNAME)`" -D `"$databaseName`" --protocol=tcp < `"$sqlFullPath`""
  cmd.exe /c $cmd | Out-Host
  if ($LASTEXITCODE -ne 0) {
    throw "mysql failed (exitcode=$LASTEXITCODE): $sqlFilePath"
  }
}

$backendRoot = Resolve-Path (Join-Path $PSScriptRoot '..')
$envFile = Join-Path $backendRoot '.smoke-env.ps1'
$loadedEnvFile = Test-Path $envFile
if ($loadedEnvFile) {
  . $envFile
} else {
  $hasCloudEnv = ($env:DB_HOST -and $env:DB_PORT) -and
    ($env:DB_MASTER_USERNAME -or $env:DB_USER -or $env:DB_USERNAME) -and
    ($env:DB_MASTER_PASSWORD -or $env:DB_PASSWORD)

  if ($hasCloudEnv) {
    Write-Host "[SMOKE] .smoke-env.ps1 not found, using existing environment variables." -ForegroundColor Yellow
  } else {
    $envExample = Join-Path $backendRoot '.smoke-env.ps1.example'
    if (Test-Path $envExample) {
      Copy-Item -Force $envExample $envFile
      Write-Host "[SMOKE] Created env template: $envFile" -ForegroundColor Yellow
      Write-Host "[SMOKE] Please edit DB_URL/DB_USERNAME/DB_PASSWORD (or provide cloud DB env vars), then re-run." -ForegroundColor Yellow
      exit 2
    }
    Write-Host "[SMOKE] Missing env file: $envFile" -ForegroundColor Yellow
    Write-Host "[SMOKE] Create it (do NOT commit). See docs/SMOKE_TESTS.md." -ForegroundColor Yellow
    exit 2
  }
}

if (-not $env:SPRING_PROFILES_ACTIVE) {
  $env:SPRING_PROFILES_ACTIVE = 'dev'
}

# Auto-use cloud DB settings only when no local env file is present.
if ($env:DB_HOST -and $env:DB_PORT) {
  $cloudDb = 'project_pilot'
  $env:DB_URL = "jdbc:mysql://$($env:DB_HOST):$($env:DB_PORT)/${cloudDb}?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true"
  $env:DB_NAME = $cloudDb
  $env:DB_DATABASE = $cloudDb
  if ($env:DB_MASTER_USERNAME) { $env:DB_USERNAME = $env:DB_MASTER_USERNAME }
  elseif ($env:DB_USER) { $env:DB_USERNAME = $env:DB_USER }
  if ($env:DB_MASTER_PASSWORD) { $env:DB_PASSWORD = $env:DB_MASTER_PASSWORD }
  $dbName = $cloudDb
}

$dbInfo = Initialize-SmokeDbEnvironment
$dbName = $dbInfo.DatabaseName

$script:Steps = @()
$script:MySqlCliPath = $null
$runId = (Get-Date).ToString('yyyyMMdd_HHmmss')
$runIdShort = (Get-Date).ToString('MMddHHmmss')
$username = "smk${runIdShort}"
$password = "ChangeMe#2026!"
$projectTypeOtherZh = [string]::Concat([char]0x5176, [char]0x4ED6) # 其他
$projectStatusInProgressZh = [string]::Concat([char]0x8FDB, [char]0x884C, [char]0x4E2D) # 进行中

$proc = $null
$stdoutLog = $null
$stderrLog = $null
try {
  if (-not $SkipBackendStart) {
    $jar = Join-Path $backendRoot 'target/project-pilot-backend-1.0.0.jar'
    $migrationSqlFiles = @(
      (Join-Path $backendRoot 'src/main/resources/sql/13_notifications.sql'),
      (Join-Path $backendRoot 'src/main/resources/sql/15_risks.sql'),
      (Join-Path $backendRoot 'src/main/resources/sql/16_announcements_banners.sql')
    )
    Assert-MigrationPreflight -databaseName $dbName -sqlFiles $migrationSqlFiles -dbInfo $dbInfo

    if (-not (Test-Path $jar)) {
      Write-Host "[SMOKE] Building backend jar..." -ForegroundColor Cyan
      cmd.exe /c "cd /d $($backendRoot.Path) && mvn -q -DskipTests package" | Out-Host
    }

    # Ensure risks table exists (required by health calculation)
    try {
      $sqlFile = Join-Path $backendRoot 'src/main/resources/sql/15_risks.sql'
      if ($dbName -and (Test-Path $sqlFile)) {
        $existingRisksTable = Invoke-MysqlQuery -databaseName $dbName -sql "SHOW TABLES LIKE 'risks';"
        if (-not $existingRisksTable) {
          Invoke-MysqlFile -sqlFilePath $sqlFile -databaseName $dbName
          Write-Step 'db.migrate.risks' 'ok' "applied 15_risks.sql to $dbName"
        } else {
          Write-Step 'db.migrate.risks' 'skip' 'already exists'
        }
      } else {
        Write-Step 'db.migrate.risks' 'skip' 'missing dbName or sqlFile'
      }
    } catch {
      Write-Step 'db.migrate.risks' 'fail' $_.Exception.Message
      throw
    }

    # Ensure notifications table exists (task 1) before starting backend
    try {
      $sqlFile = Join-Path $backendRoot 'src/main/resources/sql/13_notifications.sql'
      if ($dbName -and (Test-Path $sqlFile)) {
        Invoke-MysqlFile -sqlFilePath $sqlFile -databaseName $dbName
        Write-Step 'db.migrate.notifications' 'ok' "applied 13_notifications.sql to $dbName"
      } else {
        Write-Step 'db.migrate.notifications' 'skip' 'missing dbName or sqlFile'
      }
    } catch {
      Write-Step 'db.migrate.notifications' 'fail' $_.Exception.Message
      throw
    }

    # Ensure banners and announcements tables exist (schema drift fix)
    try {
      $sqlFile = Join-Path $backendRoot 'src/main/resources/sql/16_announcements_banners.sql'
      if ($dbName -and (Test-Path $sqlFile)) {
        $requiredTablesSql = "SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA='${dbName}' AND TABLE_NAME IN ('announcements','announcement_reads','banners','banner_dismissals');"
        $requiredTablesRaw = Invoke-MysqlQuery -databaseName $dbName -sql $requiredTablesSql
        $requiredTablesCount = 0
        if ($requiredTablesRaw) { $requiredTablesCount = [int]($requiredTablesRaw | Select-Object -First 1) }

        if ($requiredTablesCount -lt 4) {
          Invoke-MysqlFile -sqlFilePath $sqlFile -databaseName $dbName
          Write-Step 'db.migrate.announcements_banners' 'ok' "applied 16_announcements_banners.sql to $dbName"
        } else {
          Write-Step 'db.migrate.announcements_banners' 'skip' 'already exists'
        }
      } else {
        Write-Step 'db.migrate.announcements_banners' 'skip' 'missing dbName or sqlFile'
      }
    } catch {
      Write-Step 'db.migrate.announcements_banners' 'fail' $_.Exception.Message
      throw
    }

    Write-Host "[SMOKE] Starting backend..." -ForegroundColor Cyan
    $logDir = Join-Path $backendRoot 'run-logs'
    New-Item -ItemType Directory -Force -Path $logDir | Out-Null
    $stdoutLog = Join-Path $logDir "smoke-${runId}-stdout.log"
    $stderrLog = Join-Path $logDir "smoke-${runId}-stderr.log"
    $proc = Start-Process -FilePath 'java' -ArgumentList @(
      '-jar',
      $jar,
      "--spring.profiles.active=$env:SPRING_PROFILES_ACTIVE"
    ) -WorkingDirectory $backendRoot.Path -PassThru -WindowStyle Hidden -RedirectStandardOutput $stdoutLog -RedirectStandardError $stderrLog

    Wait-Port -port 8080 -timeoutSeconds 90
  }

  # 0. Minimal unauthenticated smoke
  try {
    $status = Assert-HttpStatus -method 'GET' -path '/api/projects' -expectedStatusCodes @(401, 403) -headers @{} -stepName 'smoke.projects.unauthorized'
    Write-Step 'smoke.projects.unauthorized' 'ok' "status=$status"
  } catch {
    Write-Step 'smoke.projects.unauthorized' 'fail' $_.Exception.Message
    throw
  }

  try {
    $status = Assert-HttpStatus -method 'GET' -path '/api/banners/active?position=TOP' -expectedStatusCodes @(200) -headers @{} -stepName 'smoke.banners.active'
    Write-Step 'smoke.banners.active' 'ok' "status=$status"
  } catch {
    Write-Step 'smoke.banners.active' 'fail' $_.Exception.Message
    throw
  }

  # A. Auth
  try {
    $resp = Invoke-ApiJson -method 'POST' -path '/api/auth/register' -body @{
      username = $username
      password = $password
      nickname = $username
      email = "${username}@example.com"
    } -headers @{}
    Assert-OkEnvelope $resp 'auth.register'
    Write-Step 'auth.register' 'ok' 'registered'
  } catch {
    Write-Step 'auth.register' 'fail' (Get-HttpErrorDetail $_)
    throw
  }

  $token = $null
  $userId = $null
  $isSuperAdmin = $false
  try {
    $resp = Invoke-ApiJson -method 'POST' -path '/api/auth/login' -body @{
      username = $username
      password = $password
    } -headers @{}
    Assert-OkEnvelope $resp 'auth.login'
    $token = $resp.data.token
    $userId = $resp.data.userId
    if (-not $token) { throw "missing token" }
    Write-Step 'auth.login' 'ok' 'token issued'
  } catch {
    Write-Step 'auth.login' 'fail' $_.Exception.Message
    throw
  }

  $headers = @{ Authorization = "Bearer $token" }

  try {
    $resp = Invoke-ApiJson -method 'GET' -path '/api/auth/me' -body $null -headers $headers
    Assert-OkEnvelope $resp 'auth.me'
    if ($null -ne $resp.data -and $null -ne $resp.data.isSuperAdmin) {
      $isSuperAdmin = [bool]$resp.data.isSuperAdmin
    }
    Write-Step 'auth.me' 'ok' "userId=$($resp.data.id)"
  } catch {
    Write-Step 'auth.me' 'fail' $_.Exception.Message
    throw
  }

  # B. Projects
  $projectId = $null
  try {
    $resp = Invoke-ApiJson -method 'POST' -path '/api/projects' -body @{
      name = "__smoke__project__${runId}"
      type = $projectTypeOtherZh
      startDate = (Get-Date).AddDays(-7).ToString('yyyy-MM-dd')
      endDate = (Get-Date).AddDays(7).ToString('yyyy-MM-dd')
      budget = 10000
      description = "smoke test project ${runId}"
    } -headers $headers
    Assert-OkEnvelope $resp 'projects.create'
    $projectId = $resp.data.id
    Write-Step 'projects.create' 'ok' "projectId=$projectId"
  } catch {
    Write-Step 'projects.create' 'fail' $_.Exception.Message
    throw
  }

  try {
    $resp = Invoke-ApiJson -method 'GET' -path "/api/projects/${projectId}" -body $null -headers $headers
    Assert-OkEnvelope $resp 'projects.detail'
    Write-Step 'projects.detail' 'ok' $resp.data.name
  } catch {
    Write-Step 'projects.detail' 'fail' $_.Exception.Message
    throw
  }

  try {
    $resp = Invoke-ApiJson -method 'PUT' -path "/api/projects/${projectId}" -body @{
      name = "__smoke__project__${runId}__updated"
      type = $projectTypeOtherZh
      startDate = (Get-Date).AddDays(-7).ToString('yyyy-MM-dd')
      endDate = (Get-Date).AddDays(7).ToString('yyyy-MM-dd')
      budget = 10001
      description = "smoke test project updated ${runId}"
    } -headers $headers
    Assert-OkEnvelope $resp 'projects.update'
    Write-Step 'projects.update' 'ok' 'updated'
  } catch {
    Write-Step 'projects.update' 'fail' $_.Exception.Message
    throw
  }

  try {
    $resp = Invoke-ApiJson -method 'PUT' -path "/api/projects/${projectId}/status" -body @{ status = $projectStatusInProgressZh } -headers $headers
    Assert-OkEnvelope $resp 'projects.updateStatus'
    Write-Step 'projects.updateStatus' 'ok' 'status=zh_in_progress'
  } catch {
    Write-Step 'projects.updateStatus' 'fail' $_.Exception.Message
    throw
  }

  # C. Tasks
  $taskId = $null
  try {
    $resp = Invoke-ApiJson -method 'POST' -path '/api/tasks' -body @{
      title = "__smoke__task__${runId}"
      projectId = $projectId
      status = 'todo'
      priority = 'P2'
    } -headers $headers
    Assert-OkEnvelope $resp 'tasks.create'
    $taskId = $resp.data.id
    Write-Step 'tasks.create' 'ok' "taskId=$taskId"
  } catch {
    Write-Step 'tasks.create' 'fail' $_.Exception.Message
    throw
  }

  try {
    $resp = Invoke-ApiJson -method 'GET' -path "/api/tasks?projectId=$projectId&page=1&perPage=15" -body $null -headers $headers
    Assert-OkEnvelope $resp 'tasks.list'
    Write-Step 'tasks.list' 'ok' 'listed'
  } catch {
    Write-Step 'tasks.list' 'fail' $_.Exception.Message
    throw
  }

  try {
    $resp = Invoke-ApiJson -method 'PUT' -path "/api/tasks/${taskId}/move" -body @{ status = 'in_progress'; sortOrder = 1 } -headers $headers
    Assert-OkEnvelope $resp 'tasks.move'
    Write-Step 'tasks.move' 'ok' 'moved'
  } catch {
    Write-Step 'tasks.move' 'fail' $_.Exception.Message
    throw
  }

  # D. Notifications
  $notificationId = $null
  try {
    $resp = Invoke-ApiJson -method 'POST' -path '/api/notifications/send' -body @{
      userId = $userId
      type = 'info'
      title = "__smoke__notif__${runId}"
      content = "smoke notification ${runId}"
      data = @{ runId = $runId }
    } -headers $headers

    if (-not $isSuperAdmin) {
      throw "Step 'notifications.send' expected 403 for non-admin user, but got success"
    }
    Assert-OkEnvelope $resp 'notifications.send'
    Write-Step 'notifications.send' 'ok' 'sent'
  } catch {
    $detail = Get-HttpErrorDetail $_
    if ((-not $isSuperAdmin) -and $detail.StartsWith('HTTP 403')) {
      Write-Step 'notifications.send' 'ok' 'status=403 (expected for non-admin user)'
    } else {
      Write-Step 'notifications.send' 'fail' $detail
      throw
    }
  }

  try {
    $resp = Invoke-ApiJson -method 'GET' -path "/api/notifications/list/${userId}?page=0&size=20" -body $null -headers $headers
    Assert-OkEnvelope $resp 'notifications.list'
    if ($resp.data -is [System.Collections.IEnumerable]) {
      $first = $resp.data | Select-Object -First 1
      if ($first -and $first.id) { $notificationId = [long]$first.id }
    }
    Write-Step 'notifications.list' 'ok' "notificationId=$notificationId"
  } catch {
    Write-Step 'notifications.list' 'fail' $_.Exception.Message
    throw
  }

  if ($notificationId) {
    try {
      $resp = Invoke-ApiJson -method 'POST' -path "/api/notifications/read/${notificationId}" -body $null -headers $headers
      Assert-OkEnvelope $resp 'notifications.read'
      Write-Step 'notifications.read' 'ok' 'read'
    } catch {
      Write-Step 'notifications.read' 'fail' $_.Exception.Message
      throw
    }
  } else {
    Write-Step 'notifications.read' 'skip' 'missing notificationId'
  }

  # E. Health
  try {
    $resp = Invoke-ApiJson -method 'POST' -path "/api/projects/health/calculate/${projectId}" -body $null -headers $headers
    Assert-OkEnvelope $resp 'health.calculate'
    Write-Step 'health.calculate' 'ok' "healthScore=$($resp.data.healthScore)"
  } catch {
    Write-Step 'health.calculate' 'fail' $_.Exception.Message
    throw
  }

  try {
    $resp = Invoke-ApiJson -method 'GET' -path "/api/projects/health/history/${projectId}?days=1" -body $null -headers $headers
    Assert-OkEnvelope $resp 'health.history'
    Write-Step 'health.history' 'ok' 'history ok'
  } catch {
    Write-Step 'health.history' 'fail' $_.Exception.Message
    throw
  }

  Write-Host "[SMOKE] OK" -ForegroundColor Green
  $script:Steps | Format-Table -AutoSize | Out-Host
  exit 0
} catch {
  Write-Host "[SMOKE] FAILED: $($_.Exception.Message)" -ForegroundColor Red
  if ($stderrLog -and (Test-Path $stderrLog)) {
    Write-Host "[SMOKE] Backend stderr (tail):" -ForegroundColor Yellow
    Get-Content -Encoding UTF8 $stderrLog -Tail 120 | Out-Host
  }
  if ($stdoutLog -and (Test-Path $stdoutLog)) {
    Write-Host "[SMOKE] Backend stdout (tail):" -ForegroundColor Yellow
    Get-Content -Encoding UTF8 $stdoutLog -Tail 120 | Out-Host
  }
  $script:Steps | Format-Table -AutoSize | Out-Host
  exit 1
} finally {
  if ($proc -and -not $proc.HasExited) {
    try {
      Stop-Process -Id $proc.Id -Force
    } catch {
      # ignore
    }
  }
}
