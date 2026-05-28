$ErrorActionPreference = 'Stop'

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

$projectRoot = Resolve-Path (Join-Path $PSScriptRoot '..')
$frontendRoot = Join-Path $projectRoot 'frontend'
$frontendPort = 5173

# Stop process bound to frontend port if any
try {
  $conn = Get-NetTCPConnection -LocalPort $frontendPort -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
  if ($conn -and $conn.OwningProcess) {
    Stop-Process -Id $conn.OwningProcess -Force -ErrorAction SilentlyContinue
    Start-Sleep -Milliseconds 500
  }
} catch {
  # ignore
}

$logDir = Join-Path $frontendRoot 'run-logs'
New-Item -ItemType Directory -Force -Path $logDir | Out-Null
$runId = (Get-Date).ToString('yyyyMMdd_HHmmss')
$stdout = Join-Path $logDir "dev-$runId-stdout.log"
$stderr = Join-Path $logDir "dev-$runId-stderr.log"

$proc = Start-Process -FilePath 'cmd.exe' -ArgumentList "/c npm run dev -- --host 127.0.0.1 --port $frontendPort" -WorkingDirectory $frontendRoot -PassThru -WindowStyle Hidden -RedirectStandardOutput $stdout -RedirectStandardError $stderr

if (-not (Wait-Port -port $frontendPort -timeoutSeconds 60)) {
  throw "Timed out waiting for frontend port $frontendPort. See logs: $stderr"
}

$status = $null
try {
  $r = Invoke-WebRequest -UseBasicParsing -TimeoutSec 5 -Uri "http://127.0.0.1:$frontendPort/api/auth/login" -Method Options
  $status = $r.StatusCode
} catch {
  try { $status = [int]$_.Exception.Response.StatusCode } catch { $status = -1 }
}

Write-Output "frontend_pid=$($proc.Id)"
Write-Output "frontend_stdout=$stdout"
Write-Output "frontend_stderr=$stderr"
Write-Output "probe_/api/auth/login_OPTIONS_status=$status"
