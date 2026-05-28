[CmdletBinding()]
param(
    [string]$Profile = 'dev',
    [int]$Port = 8080,
    [switch]$Background,
    [string]$DbUrl,
    [string]$DbHost,
    [int]$DbPort,
    [string]$DbName,
    [string]$DbUsername,
    [string]$DbPassword
)

$ErrorActionPreference = 'Stop'

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$backendDir = Split-Path -Parent $scriptDir
$envFile = Join-Path $backendDir '.smoke-env.ps1'
$logDir = Join-Path $backendDir 'run-logs'

if (Test-Path $envFile) {
    . $envFile
}

if ($PSBoundParameters.ContainsKey('DbUrl')) {
    $env:DB_URL = $DbUrl
}

if ($PSBoundParameters.ContainsKey('DbHost')) {
    $env:DB_HOST = $DbHost
}

if ($PSBoundParameters.ContainsKey('DbPort')) {
    $env:DB_PORT = [string]$DbPort
}

if ($PSBoundParameters.ContainsKey('DbName')) {
    $env:DB_NAME = $DbName
}

if ($PSBoundParameters.ContainsKey('DbUsername')) {
    $env:DB_USERNAME = $DbUsername
    $env:DB_MASTER_USERNAME = $DbUsername
}

if ($PSBoundParameters.ContainsKey('DbPassword')) {
    $env:DB_PASSWORD = $DbPassword
    $env:DB_MASTER_PASSWORD = $DbPassword
}

if (-not $PSBoundParameters.ContainsKey('DbUrl') -and
    ($PSBoundParameters.ContainsKey('DbHost') -or $PSBoundParameters.ContainsKey('DbPort') -or $PSBoundParameters.ContainsKey('DbName'))) {
    $resolvedHost = if ($env:DB_HOST) { $env:DB_HOST } else { 'localhost' }
    $resolvedPort = if ($env:DB_PORT) { $env:DB_PORT } else { '3306' }
    $resolvedName = if ($env:DB_NAME) { $env:DB_NAME } else { 'project_pilot' }
    $env:DB_URL = "jdbc:mysql://${resolvedHost}:${resolvedPort}/${resolvedName}?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true"
}

$mavenArgs = @(
    'spring-boot:run',
    "-Dspring-boot.run.profiles=$Profile",
    "-Dspring-boot.run.arguments=--server.port=$Port"
)

if ($Background) {
    New-Item -ItemType Directory -Force -Path $logDir | Out-Null

    $timestamp = Get-Date -Format 'yyyyMMdd-HHmmss'
    $stdoutLog = Join-Path $logDir "backend-$Profile-$Port-$timestamp.log"
    $stderrLog = Join-Path $logDir "backend-$Profile-$Port-$timestamp.err.log"

    $childArgs = @(
        '-NoProfile',
        '-File',
        $MyInvocation.MyCommand.Path,
        '-Profile',
        $Profile,
        '-Port',
        [string]$Port
    )

    if ($PSBoundParameters.ContainsKey('DbUrl')) {
        $childArgs += @('-DbUrl', $DbUrl)
    }
    if ($PSBoundParameters.ContainsKey('DbHost')) {
        $childArgs += @('-DbHost', $DbHost)
    }
    if ($PSBoundParameters.ContainsKey('DbPort')) {
        $childArgs += @('-DbPort', [string]$DbPort)
    }
    if ($PSBoundParameters.ContainsKey('DbName')) {
        $childArgs += @('-DbName', $DbName)
    }
    if ($PSBoundParameters.ContainsKey('DbUsername')) {
        $childArgs += @('-DbUsername', $DbUsername)
    }
    if ($PSBoundParameters.ContainsKey('DbPassword')) {
        $childArgs += @('-DbPassword', $DbPassword)
    }

    $process = Start-Process -FilePath 'pwsh.exe' `
        -ArgumentList $childArgs `
        -WorkingDirectory $backendDir `
        -RedirectStandardOutput $stdoutLog `
        -RedirectStandardError $stderrLog `
        -PassThru

    Write-Host "Backend started in background. PID=$($process.Id) Stdout=$stdoutLog Stderr=$stderrLog"
    exit 0
}

& mvn.cmd @mavenArgs
