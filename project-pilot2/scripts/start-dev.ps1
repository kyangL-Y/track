param(
  [switch]$BuildOnly,
  [switch]$RunOnly,
  [int]$BuildTimeoutSeconds = 180
)

$ErrorActionPreference = 'Stop'

if ($BuildOnly -and $RunOnly) {
  throw "BuildOnly and RunOnly cannot be used together."
}

function Get-PortOwnerInfo([int]$port) {
  try {
    $conn = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
    if (-not $conn) { return $null }

    $ownerPid = [int]$conn.OwningProcess
    $proc = Get-CimInstance Win32_Process -Filter "ProcessId = $ownerPid" -ErrorAction SilentlyContinue | Select-Object -First 1
    if (-not $proc) {
      return [pscustomobject]@{ ProcessId = $ownerPid; Name = 'unknown'; CommandLine = '' }
    }

    return [pscustomobject]@{
      ProcessId = $ownerPid
      Name = $proc.Name
      CommandLine = $proc.CommandLine
    }
  } catch {
    return $null
  }
}

function Assert-PortAvailable([int]$port, [string]$serviceName) {
  $owner = Get-PortOwnerInfo -port $port
  if ($null -ne $owner) {
    Write-Host "[DEV] Port $port is already in use by PID $($owner.ProcessId) ($($owner.Name))." -ForegroundColor Yellow
    if ($owner.CommandLine) {
      Write-Host "[DEV] Command: $($owner.CommandLine)" -ForegroundColor Yellow
    }
    throw "Cannot start ${serviceName}: port $port is already in use."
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
        return $true
      }
      $client.Close()
    } catch {
      # ignore
    }
    Start-Sleep -Milliseconds 500
  }
  return $false
}

function Wait-ProcessWithHeartbeat([System.Diagnostics.Process]$process, [int]$timeoutSeconds, [string]$label) {
  $stopwatch = [System.Diagnostics.Stopwatch]::StartNew()
  $nextHeartbeat = 30
  while (-not $process.HasExited -and $stopwatch.Elapsed.TotalSeconds -lt $timeoutSeconds) {
    Start-Sleep -Seconds 5
    if ($stopwatch.Elapsed.TotalSeconds -ge $nextHeartbeat) {
      Write-Host "[DEV] $label still running ($([int]$stopwatch.Elapsed.TotalSeconds)s)..." -ForegroundColor DarkGray
      $nextHeartbeat += 30
    }
  }

  if (-not $process.HasExited) {
    Stop-Process -Id $process.Id -Force -ErrorAction SilentlyContinue
    return $false
  }

  return $true
}

function Stop-ProcessIfRunning($process) {
  if ($null -eq $process) {
    return
  }

  try {
    if (-not $process.HasExited) {
      Stop-Process -Id $process.Id -Force -ErrorAction SilentlyContinue
    }
  } catch {
    # ignore cleanup failures
  }
}

function Stop-JavaOnPort([int]$port) {
  try {
    $listener = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($null -eq $listener) { return $false }

    $pid = [int]$listener.OwningProcess
    $proc = Get-Process -Id $pid -ErrorAction SilentlyContinue
    if ($null -ne $proc -and $proc.ProcessName -like 'java*') {
      Stop-Process -Id $pid -Force -ErrorAction SilentlyContinue
      return $true
    }
  } catch {
    return $false
  }

  return $false
}

function Get-FirstSetEnvValue([string[]]$names) {
  foreach ($name in $names) {
    if (Test-Path "Env:$name") {
      return (Get-Item "Env:$name").Value
    }
  }
  return $null
}

function Import-OptionalEnvScript([string]$path, [string[]]$preserveNames) {
  if (-not (Test-Path $path)) {
    return $false
  }

  $preservedValues = @{}
  foreach ($name in $preserveNames) {
    if (Test-Path "Env:$name") {
      $preservedValues[$name] = (Get-Item "Env:$name").Value
    }
  }

  . $path

  foreach ($entry in $preservedValues.GetEnumerator()) {
    [Environment]::SetEnvironmentVariable($entry.Key, [string]$entry.Value, 'Process')
  }

  return $true
}

$projectRoot = Resolve-Path (Join-Path $PSScriptRoot '..')
$backendRoot = Join-Path $projectRoot 'backend'
$frontendRoot = Join-Path $projectRoot 'frontend'
$backendPort = 8080
$frontendPort = 5173

$initialDbEnv = @{}
foreach ($name in @(
  'DB_URL',
  'DB_USERNAME',
  'DB_PASSWORD',
  'DB_HOST',
  'DB_PORT',
  'DB_NAME',
  'DB_DATABASE',
  'DB_MASTER_USERNAME',
  'DB_MASTER_PASSWORD',
  'DB_USER'
)) {
  if (Test-Path "Env:$name") {
    $initialDbEnv[$name] = (Get-Item "Env:$name").Value
  }
}

# --- Backend env: optionally load shared env file and normalize DB vars (do not print secrets) ---
$backendEnvScript = Join-Path $backendRoot '.smoke-env.ps1'
$loadedBackendEnv = Import-OptionalEnvScript -path $backendEnvScript -preserveNames @(
  'REDIS_HOST',
  'REDIS_PORT',
  'REDIS_PASSWORD'
)
if ($loadedBackendEnv) {
  Write-Host "[DEV] Loaded optional backend env script: $backendEnvScript" -ForegroundColor DarkGray
}

$cloudDbHost = if ($initialDbEnv.ContainsKey('DB_HOST')) { [string]$initialDbEnv['DB_HOST'] } else { $null }
$cloudDbPort = if ($initialDbEnv.ContainsKey('DB_PORT')) { [string]$initialDbEnv['DB_PORT'] } else { $null }
$cloudDbUsername = $null
foreach ($name in @('DB_MASTER_USERNAME', 'DB_USER', 'DB_USERNAME')) {
  if ($initialDbEnv.ContainsKey($name) -and -not [string]::IsNullOrWhiteSpace([string]$initialDbEnv[$name])) {
    $cloudDbUsername = [string]$initialDbEnv[$name]
    break
  }
}
$cloudDbPassword = $null
foreach ($name in @('DB_MASTER_PASSWORD', 'DB_PASSWORD')) {
  if ($initialDbEnv.ContainsKey($name)) {
    $cloudDbPassword = [string]$initialDbEnv[$name]
    break
  }
}
$useCloudDb = (-not [string]::IsNullOrWhiteSpace($cloudDbHost)) -and
  (-not [string]::IsNullOrWhiteSpace($cloudDbPort)) -and
  (-not [string]::IsNullOrWhiteSpace($cloudDbUsername)) -and
  ($null -ne $cloudDbPassword)

$dbSource = 'env'
$dbUrl = $null
$dbHost = $null
$dbPort = $null
$dbName = 'project_pilot'
$dbUsername = $null
$dbPassword = $null

if ($useCloudDb) {
  $dbSource = 'cloud-env'
  $dbHost = $cloudDbHost
  $dbPort = $cloudDbPort
  $dbUsername = $cloudDbUsername
  $dbPassword = $cloudDbPassword
  $dbUrl = "jdbc:mysql://$dbHost`:$dbPort/${dbName}?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true"
} else {
  $dbSource = if ($loadedBackendEnv) { 'backend/.smoke-env.ps1' } else { 'process-env' }
  $dbUrl = Get-FirstSetEnvValue @('DB_URL')
  $dbHost = Get-FirstSetEnvValue @('DB_HOST')
  $dbPort = Get-FirstSetEnvValue @('DB_PORT')
  $dbName = Get-FirstSetEnvValue @('DB_NAME', 'DB_DATABASE')
  if ([string]::IsNullOrWhiteSpace($dbName)) {
    $dbName = 'project_pilot'
  }
  if ([string]::IsNullOrWhiteSpace($dbUrl) -and -not [string]::IsNullOrWhiteSpace($dbHost)) {
    if ([string]::IsNullOrWhiteSpace($dbPort)) {
      $dbPort = '3306'
    }
    $dbUrl = "jdbc:mysql://$dbHost`:$dbPort/${dbName}?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true"
  }
  $dbUsername = Get-FirstSetEnvValue @('DB_USERNAME', 'DB_MASTER_USERNAME', 'DB_USER')
  $dbPassword = Get-FirstSetEnvValue @('DB_PASSWORD', 'DB_MASTER_PASSWORD')
}

if (-not [string]::IsNullOrWhiteSpace($dbUrl)) {
  $env:DB_URL = $dbUrl
  $env:SPRING_DATASOURCE_URL = $dbUrl
}

if ($null -ne $dbUsername) {
  $env:DB_USERNAME = $dbUsername
  $env:SPRING_DATASOURCE_USERNAME = $dbUsername
}

if ($null -ne $dbPassword) {
  $env:DB_PASSWORD = $dbPassword
  $env:SPRING_DATASOURCE_PASSWORD = $dbPassword
}
$env:DB_HOST = $dbHost
$env:DB_PORT = $dbPort
$env:DB_NAME = $dbName
$env:DB_DATABASE = $dbName
if (-not $env:SPRING_PROFILES_ACTIVE) { $env:SPRING_PROFILES_ACTIVE = 'dev' }

if (-not [string]::IsNullOrWhiteSpace($dbUrl)) {
  $dbTarget = $dbUrl
  if ($dbUrl -match 'jdbc:mysql://([^:/?]+):?(\d+)?/([^?]+)') {
    $dbTarget = "$($matches[1]):$($matches[2])/$($matches[3])"
  }
  Write-Host "[DEV] Backend datasource target: $dbTarget ($dbSource)" -ForegroundColor DarkGray
}

$runId = (Get-Date).ToString('yyyyMMdd_HHmmss')

# --- Start backend ---
$backendLogDir = Join-Path $backendRoot 'run-logs'
New-Item -ItemType Directory -Force -Path $backendLogDir | Out-Null
$backendStdout = Join-Path $backendLogDir "dev-$runId-stdout.log"
$backendStderr = Join-Path $backendLogDir "dev-$runId-stderr.log"

Assert-PortAvailable -port $backendPort -serviceName 'backend'

$mvnLog = Join-Path $backendLogDir "dev-$runId-mvn.log"
$mvnErr = Join-Path $backendLogDir "dev-$runId-mvn.err.log"
$mvnTimedOut = $false
$jar = Join-Path $backendRoot 'target/project-pilot-backend-1.0.0.jar'

if (-not $RunOnly) {
  Write-Host "[DEV] Building backend jar..." -ForegroundColor Cyan
  $killedBackendForBuild = Stop-JavaOnPort -port $backendPort
  if ($killedBackendForBuild) {
    Start-Sleep -Milliseconds 500
  }
  $mvnProc = Start-Process -FilePath 'cmd.exe' -ArgumentList @(
    '/c',
    "cd /d $($backendRoot) && mvn -q -DskipTests package"
  ) -WorkingDirectory $backendRoot -PassThru -WindowStyle Hidden -RedirectStandardOutput $mvnLog -RedirectStandardError $mvnErr

  $mvnCompleted = Wait-ProcessWithHeartbeat -process $mvnProc -timeoutSeconds $BuildTimeoutSeconds -label 'Backend build'
  if (-not $mvnCompleted) {
    $mvnTimedOut = $true
    Write-Host "[DEV] Backend build timed out after $BuildTimeoutSeconds s. Using existing jar if available." -ForegroundColor Yellow
  }

  if (-not $mvnTimedOut -and $mvnProc.ExitCode -ne 0) {
    $mvnLogText = ''
    if (Test-Path $mvnLog) {
      $mvnLogText = Get-Content -Raw -Encoding UTF8 $mvnLog
    }
    $needsRetry = ($mvnLogText -match 'Unable to rename' -or $mvnLogText -match 'jar\.original')
    if ($needsRetry) {
      $killedBackendForBuild = Stop-JavaOnPort -port $backendPort
      if ($killedBackendForBuild) {
        Write-Host "[DEV] Retrying backend build after stopping java on port $backendPort..." -ForegroundColor Yellow
        $mvnProc = Start-Process -FilePath 'cmd.exe' -ArgumentList @(
          '/c',
          "cd /d $($backendRoot) && mvn -q -DskipTests package"
        ) -WorkingDirectory $backendRoot -PassThru -WindowStyle Hidden -RedirectStandardOutput $mvnLog -RedirectStandardError $mvnErr
        $mvnCompleted = Wait-ProcessWithHeartbeat -process $mvnProc -timeoutSeconds $BuildTimeoutSeconds -label 'Backend build (retry)'
        if (-not $mvnCompleted) {
          $mvnTimedOut = $true
          Write-Host "[DEV] Backend build timed out after $BuildTimeoutSeconds s. Using existing jar if available." -ForegroundColor Yellow
        }
      }
    }
  }

  $mvnLogHasError = $false
  if (Test-Path $mvnLog) {
    $mvnLogHasError = (Select-String -Path $mvnLog -Pattern '^\[ERROR\]' -Quiet)
  }
  if (-not $mvnTimedOut -and (($mvnProc.ExitCode -as [int]) -ne 0 -or $mvnLogHasError)) {
    if (Test-Path $jar) {
      Write-Host "[DEV] Backend build failed. Using existing jar." -ForegroundColor Yellow
    } else {
      throw "Backend build failed."
    }
  }
}

if (-not (Test-Path $jar)) {
  throw "Backend jar not found: $jar"
}

if ($BuildOnly) {
  Write-Host "[DEV] Build only completed. Jar: $jar" -ForegroundColor Green
  Write-Host "[DEV] Backend build log: $mvnLog / $mvnErr" -ForegroundColor Green
  return
}

Write-Host "[DEV] Starting backend: http://127.0.0.1:$backendPort" -ForegroundColor Cyan
$backendProc = Start-Process -FilePath 'java' -ArgumentList @(
  '-jar',
  $jar,
  "--spring.profiles.active=$env:SPRING_PROFILES_ACTIVE",
  "--server.port=$backendPort"
) -WorkingDirectory $backendRoot -PassThru -WindowStyle Hidden -RedirectStandardOutput $backendStdout -RedirectStandardError $backendStderr

if (-not (Wait-Port -port $backendPort -timeoutSeconds 60)) {
  throw "Timed out waiting for backend port $backendPort. See logs: $backendStderr"
}

# --- Frontend ---
# We serve pre-built frontend assets from backend in dev (../frontend/dist).
# This avoids Vite/Vitest in restricted environments where Node cannot spawn piped processes (EPERM).
Write-Host "[DEV] Frontend: http://127.0.0.1:$backendPort/ (served by backend from frontend/dist)" -ForegroundColor Cyan

# --- Quick reachability checks ---
try {
  $r = Invoke-WebRequest -UseBasicParsing -TimeoutSec 5 -Uri "http://127.0.0.1:$backendPort/api/projects" -Method GET
  Write-Host "[DEV] Backend HTTP status: $($r.StatusCode)" -ForegroundColor Green
} catch {
  try {
    $code = [int]$_.Exception.Response.StatusCode
    Write-Host "[DEV] Backend HTTP status: $code (401/403 is OK)" -ForegroundColor Green
  } catch {
    Write-Host "[DEV] Backend HTTP check failed; see logs." -ForegroundColor Yellow
  }
}

try {
  $r = Invoke-WebRequest -UseBasicParsing -TimeoutSec 5 -Uri "http://127.0.0.1:$backendPort/"
  Write-Host "[DEV] Frontend HTTP status: $($r.StatusCode)" -ForegroundColor Green
} catch {
  Write-Host "[DEV] Frontend HTTP check failed; see backend logs." -ForegroundColor Yellow
}

Write-Host "[DEV] Backend PID: $($backendProc.Id)" -ForegroundColor Green
Write-Host "[DEV] Backend logs: $backendStdout / $backendStderr" -ForegroundColor Green
Write-Host "[DEV] Backend build log: $mvnLog / $mvnErr" -ForegroundColor Green

Write-Host "[DEV] To stop:" -ForegroundColor Yellow
Write-Host "  Stop-Process -Id $($backendProc.Id) -Force" -ForegroundColor Yellow
