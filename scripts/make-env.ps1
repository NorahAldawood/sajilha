# Creates .env for running Sajjilha on this computer only (called by start-windows.bat).
# Random secrets are generated here and never leave this machine. .env is git-ignored.
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$example = Join-Path $root '.env.example'
$target = Join-Path $root '.env'
if (Test-Path $target) { exit 0 }

function New-Secret([int]$length) {
    $chars = [char[]]'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789'
    $bytes = New-Object byte[] $length
    [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
    -join ($bytes | ForEach-Object { $chars[$_ % $chars.Length] })
}

$lines = Get-Content $example | ForEach-Object {
    switch -Regex ($_) {
        '^SAJJILHA_DB_PASSWORD=' { 'SAJJILHA_DB_PASSWORD=' + (New-Secret 40); break }
        '^SAJJILHA_COOKIE_SECURE=' { 'SAJJILHA_COOKIE_SECURE=false'; break }   # plain http on localhost
        default { $_ }
    }
}
Set-Content -Path $target -Value $lines -Encoding ascii
Write-Host 'Created .env with new random secrets.'
