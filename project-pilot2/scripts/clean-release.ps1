param(
  [string]$ReleaseDir = (Join-Path $PSScriptRoot '..\\release')
)

# Resolve-Path throws if the directory does not exist; only resolve after existence check.
if (-not (Test-Path -LiteralPath $ReleaseDir)) {
  Write-Host "release dir not found: $ReleaseDir"
  exit 0
}

$resolved = Resolve-Path -LiteralPath $ReleaseDir -ErrorAction SilentlyContinue
if ($resolved) {
  $ReleaseDir = $resolved.Path
}

# Remove extracted payload directories like release/YYYY-MM-DD/upload/**.
Get-ChildItem -Path $ReleaseDir -Directory -Recurse -Force |
  Where-Object { $_.Name -ieq 'upload' } |
  ForEach-Object {
    Write-Host "Removing: $($_.FullName)"
    Remove-Item -Recurse -Force $_.FullName
  }
