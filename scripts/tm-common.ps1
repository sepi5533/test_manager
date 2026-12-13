# Shared helpers of scripts/start.ps1 and scripts/stop.ps1 (Windows PowerShell 5.1 / PowerShell 7).
$ErrorActionPreference = 'Stop'

$script:Root = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$script:RunDir = Join-Path $Root '.run'
$script:LogDir = Join-Path $Root 'logs'

function Read-DotEnv {
    # KEY=VALUE lines of the project .env; OS environment variables win.
    $map = @{}
    $file = Join-Path $Root '.env'
    if (Test-Path $file) {
        foreach ($line in Get-Content $file -Encoding UTF8) {
            $t = $line.Trim()
            if ($t -eq '' -or $t.StartsWith('#') -or -not $t.Contains('=')) { continue }
            $k = $t.Substring(0, $t.IndexOf('=')).Trim()
            $v = $t.Substring($t.IndexOf('=') + 1).Trim().Trim('"').Trim("'")
            $map[$k] = $v
        }
    }
    return $map
}

function Get-Setting([string]$name, [string]$default) {
    $v = [Environment]::GetEnvironmentVariable($name)
    if ($v) { return $v }
    if ($script:DotEnv -eq $null) { $script:DotEnv = Read-DotEnv }
    if ($script:DotEnv.ContainsKey($name) -and $script:DotEnv[$name]) { return $script:DotEnv[$name] }
    return $default
}

function Get-PortOwner([int]$port) {
    # PID listening on the port, or $null.
    try {
        $c = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction Stop | Select-Object -First 1
        if ($c) { return [int]$c.OwningProcess }
    } catch {
        $line = netstat -ano -p TCP | Select-String -Pattern "^\s*TCP\s+\S+:$port\s+\S+\s+LISTENING\s+(\d+)" | Select-Object -First 1
        if ($line) { return [int]$line.Matches[0].Groups[1].Value }
    }
    return $null
}

function Stop-Tree([int]$processId) {
    if (Get-Process -Id $processId -ErrorAction SilentlyContinue) {
        & taskkill.exe /PID $processId /T /F 2>&1 | Out-Null
    }
}

function Read-Pid([string]$name) {
    $f = Join-Path $RunDir "$name.pid"
    if (Test-Path $f) {
        $t = (Get-Content $f -Raw).Trim()
        if ($t -match '^\d+$') { return [int]$t }
    }
    return $null
}

function Write-Pid([string]$name, [int]$processId) {
    New-Item -ItemType Directory -Force $RunDir | Out-Null
    Set-Content -Path (Join-Path $RunDir "$name.pid") -Value $processId -Encoding ASCII
}

function Remove-Pid([string]$name) {
    $f = Join-Path $RunDir "$name.pid"
    if (Test-Path $f) { Remove-Item $f -Force }
}

function Start-Detached([string]$exe, [string[]]$arguments, [string]$workDir, [string]$log) {
    # cmd /c "exe args > log 2>&1" through ShellExecute: the child keeps this session's environment
    # but inherits no handles, so a caller reading this script's output (VS Code task, CI) is not held open.
    $q = { param($s) if ($s -match '[\s"&|<>^]') { '"' + $s.Replace('"', '\"') + '"' } else { $s } }
    $line = (@($exe) + $arguments | ForEach-Object { & $q $_ }) -join ' '
    $cmd = '/d /s /c "' + $line + ' > "' + $log + '" 2>&1"'
    return Start-Process -FilePath $env:ComSpec -ArgumentList $cmd -WorkingDirectory $workDir -WindowStyle Hidden -PassThru
}

function Wait-Http([string]$url, [int]$seconds) {
    $deadline = (Get-Date).AddSeconds($seconds)
    while ((Get-Date) -lt $deadline) {
        try {
            $r = Invoke-WebRequest -Uri $url -UseBasicParsing -TimeoutSec 3
            if ($r.StatusCode -lt 500) { return $true }
        } catch { }
        Start-Sleep -Seconds 2
    }
    return $false
}
