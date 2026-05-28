param(
  [Parameter(Mandatory = $false)]
  [string]$BaseUrl = "http://localhost:8080",

  [Parameter(Mandatory = $false)]
  [string]$Username = "admin",

  # Optional. If omitted, the script will prompt securely.
  [Parameter(Mandatory = $false)]
  [string]$Password = "",

  [Parameter(Mandatory = $false)]
  [int]$PageSize = 50,

  # If set, poll incomplete projects to wait for async generation.
  [Parameter(Mandatory = $false)]
  [int]$PollSeconds = 0,

  [Parameter(Mandatory = $false)]
  [int]$PollTimes = 0
)

$ErrorActionPreference = "Stop"

function ConvertTo-PlainText([SecureString]$Secure) {
  $bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($Secure)
  try {
    return [Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr)
  } finally {
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
  }
}

if ([string]::IsNullOrWhiteSpace($Password)) {
  $secure = Read-Host -AsSecureString -Prompt "Password for $Username"
  $Password = ConvertTo-PlainText $secure
}

$loginBody = @{ username = $Username; password = $Password } | ConvertTo-Json
$loginResp = Invoke-RestMethod -Method Post -Uri "$BaseUrl/api/auth/login" -ContentType "application/json" -Body $loginBody
if ($loginResp.code -ne 200) {
  throw "Login failed: $($loginResp.message)"
}

$token = $loginResp.data.token
if ([string]::IsNullOrWhiteSpace($token)) {
  throw "Login succeeded but token is empty."
}

$headers = @{ Authorization = "Bearer $token" }

function Get-Projects([int]$Page) {
  $resp = Invoke-RestMethod -Method Get -Uri "$BaseUrl/api/projects?page=$Page&size=$PageSize" -Headers $headers
  if ($resp.code -ne 200) {
    throw "List projects failed: $($resp.message)"
  }
  $data = $resp.data
  if ($null -ne $data.records) { return @($data.records) }
  if ($null -ne $data.list) { return @($data.list) }
  if ($data -is [array]) { return @($data) }
  return @()
}

function Get-AiSuggestion([long]$ProjectId) {
  $resp = Invoke-RestMethod -Method Get -Uri "$BaseUrl/api/projects/$ProjectId/ai-suggestion" -Headers $headers
  if ($resp.code -ne 200) {
    throw "Get ai suggestion failed (project $ProjectId): $($resp.message)"
  }
  return $resp.data
}

function Test-Complete([object]$Suggestion) {
  if ($null -eq $Suggestion) { return $false }
  $ins = [string]$Suggestion.insights
  $ris = [string]$Suggestion.risks
  $rec = [string]$Suggestion.recommendations

  if ([string]::IsNullOrWhiteSpace($ins)) { return $false }
  if ([string]::IsNullOrWhiteSpace($ris)) { return $false }
  if ([string]::IsNullOrWhiteSpace($rec)) { return $false }

  # Treat legacy placeholders as incomplete (they should trigger async regeneration).
  if ($ins.Trim() -eq "暂无洞察") { return $false }
  if ($ris.Trim() -eq "暂无风险预警") { return $false }
  if ($rec.Trim() -eq "暂无建议") { return $false }

  if ($ins -like "*AI 正在生成*") { return $false }
  if ($ris -like "*AI 正在生成*") { return $false }
  if ($rec -like "*AI 正在生成*") { return $false }

  if ($ins -like "*AI 服务暂时不可用*") { return $false }

  return $true
}

$projects = @()
$page = 1
while ($true) {
  $batch = Get-Projects $page
  if ($batch.Count -eq 0) { break }
  $projects += $batch
  if ($batch.Count -lt $PageSize) { break }
  $page += 1
}

Write-Host "Projects: $($projects.Count)"

$results = @()
foreach ($p in $projects) {
  $pid = [long]$p.id
  $name = [string]$p.name

  $s = Get-AiSuggestion $pid
  $complete = Test-Complete $s

  if (-not $complete -and $PollTimes -gt 0 -and $PollSeconds -gt 0) {
    for ($i = 1; $i -le $PollTimes; $i++) {
      Start-Sleep -Seconds $PollSeconds
      $s2 = Get-AiSuggestion $pid
      if (Test-Complete $s2) {
        $complete = $true
        break
      }
    }
  }

  $status = if ($complete) { "OK" } else { "INCOMPLETE" }
  $results += [pscustomobject]@{
    id     = $pid
    name   = $name
    status = $status
  }
  Write-Host ("[{0}] {1} - {2}" -f $status, $pid, $name)
}

$results | Sort-Object status, id | Format-Table -AutoSize

$incomplete = @($results | Where-Object { $_.status -ne "OK" })
if ($incomplete.Count -gt 0) {
  Write-Host "Incomplete: $($incomplete.Count)"
  exit 2
}

Write-Host "All complete."
exit 0
