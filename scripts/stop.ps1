<#
.SYNOPSIS
  Test Manager backend / frontend 서버 중지 (Windows PowerShell 5.1, PowerShell 7, VS Code 터미널).

.EXAMPLE
  powershell -ExecutionPolicy Bypass -File scripts\stop.ps1             # 둘 다
  .\scripts\stop.ps1 backend
  .\scripts\stop.ps1 frontend

.NOTES
  .run\{backend,frontend}.pid 의 프로세스 트리(mvnw -> java)를 종료하고, 남아 있으면 포트를 점유한
  java / node 프로세스를 종료한다. 다른 프로그램이 같은 포트를 쓰면 종료하지 않고 알린다.
#>
param(
    [ValidateSet('all', 'backend', 'frontend')]
    [string]$Target = 'all',
    [int]$BackendPort = 0,
    [int]$FrontendPort = 0
)
. (Join-Path $PSScriptRoot 'tm-common.ps1')

if ($BackendPort -le 0) { $BackendPort = [int](Get-Setting 'SERVER_PORT' '8080') }
if ($FrontendPort -le 0) { $FrontendPort = [int](Get-Setting 'FRONTEND_PORT' '5510') }

function Stop-One([string]$name, [int]$port, [string[]]$allowed) {
    $stopped = $false
    $saved = Read-Pid $name
    if ($saved -and (Get-Process -Id $saved -ErrorAction SilentlyContinue)) {
        Stop-Tree $saved
        Write-Host "[$name] PID $saved 프로세스 트리 종료"
        $stopped = $true
    }
    Remove-Pid $name
    Start-Sleep -Milliseconds 500
    $owner = Get-PortOwner $port
    if ($owner) {
        $proc = Get-Process -Id $owner -ErrorAction SilentlyContinue
        if ($proc -and $allowed -contains $proc.ProcessName.ToLower()) {
            Stop-Tree $owner
            Write-Host "[$name] 포트 $port 점유 프로세스 $($proc.ProcessName) (PID $owner) 종료"
            $stopped = $true
        } elseif ($proc) {
            Write-Host "[$name] 포트 $port 를 $($proc.ProcessName) (PID $owner) 가 사용 중 - 직접 확인하세요 (종료하지 않음)" -ForegroundColor Yellow
        }
    }
    if (-not $stopped) { Write-Host "[$name] 실행 중이 아님" }
}

if ($Target -in 'all', 'frontend') { Stop-One 'frontend' $FrontendPort @('node') }
if ($Target -in 'all', 'backend') { Stop-One 'backend' $BackendPort @('java', 'javaw') }
