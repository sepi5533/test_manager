<#
.SYNOPSIS
  Test Manager backend / frontend 서버 기동 (Windows PowerShell 5.1, PowerShell 7, VS Code 터미널).

.EXAMPLE
  powershell -ExecutionPolicy Bypass -File scripts\start.ps1              # backend + frontend
  powershell -ExecutionPolicy Bypass -File scripts\start.ps1 backend      # backend 만
  .\scripts\start.ps1 frontend -FrontendPort 5501
  .\scripts\start.ps1 -SpringProfile prod -NoWait

.NOTES
  backend : backend\mvnw.cmd spring-boot:run (기본 프로파일 local, 포트 SERVER_PORT 또는 8080)
            local 프로파일은 frontend 폴더도 함께 서빙하므로 http://localhost:8080/ 로도 화면을 볼 수 있다.
  frontend: node scripts\frontend-server.js (포트 FRONTEND_PORT 또는 5510, Live Server 대체)
  로그    : logs\backend.log, logs\frontend.log  /  PID: .run\*.pid
  중지    : scripts\stop.ps1
#>
param(
    [ValidateSet('all', 'backend', 'frontend')]
    [string]$Target = 'all',
    [string]$SpringProfile = 'local',
    [int]$BackendPort = 0,
    [int]$FrontendPort = 0,
    [int]$WaitSeconds = 240,
    [switch]$NoWait
)
. (Join-Path $PSScriptRoot 'tm-common.ps1')

if ($BackendPort -le 0) { $BackendPort = [int](Get-Setting 'SERVER_PORT' '8080') }
if ($FrontendPort -le 0) { $FrontendPort = [int](Get-Setting 'FRONTEND_PORT' '5510') }
New-Item -ItemType Directory -Force $LogDir | Out-Null

function Start-Backend {
    $owner = Get-PortOwner $BackendPort
    if ($owner) {
        Write-Host "[backend] 포트 $BackendPort 사용 중 (PID $owner) - 이미 실행 중이면 scripts\stop.ps1 backend 후 다시 실행" -ForegroundColor Yellow
        return
    }
    if (-not (Get-Command java -ErrorAction SilentlyContinue) -and -not $env:JAVA_HOME) {
        throw '[backend] Java(JDK 17+)를 찾을 수 없음 - JAVA_HOME 또는 PATH 설정 필요'
    }
    $backend = Join-Path $Root 'backend'
    $out = Join-Path $LogDir 'backend.log'
    $mvnArgs = @('spring-boot:run', "-Dspring-boot.run.profiles=$SpringProfile", "-Dspring-boot.run.arguments=--server.port=$BackendPort")
    $p = Start-Detached (Join-Path $backend 'mvnw.cmd') $mvnArgs $backend $out
    Write-Pid 'backend' $p.Id
    Write-Host "[backend] 기동 시작 PID $($p.Id) (profile=$SpringProfile, port=$BackendPort) - 로그 $out"
    if (-not $NoWait) {
        Write-Host "[backend] 기동 대기 (최대 $WaitSeconds 초) ..."
        if (Wait-Http "http://localhost:$BackendPort/api/system/ping" $WaitSeconds) {
            Write-Host "[backend] 준비 완료  http://localhost:$BackendPort/" -ForegroundColor Green
        } elseif ($p.HasExited) {
            Write-Host "[backend] 기동 실패 - 로그 확인: $out" -ForegroundColor Red
            Get-Content $out -Tail 30 -ErrorAction SilentlyContinue
            Remove-Pid 'backend'
            exit 1
        } else {
            Write-Host "[backend] 아직 응답 없음 - 계속 기동 중일 수 있음. 로그: $out" -ForegroundColor Yellow
        }
    }
}

function Start-Frontend {
    $owner = Get-PortOwner $FrontendPort
    if ($owner) {
        Write-Host "[frontend] 포트 $FrontendPort 사용 중 (PID $owner) - VS Code Live Server 가 켜져 있으면 끄거나 -FrontendPort 지정" -ForegroundColor Yellow
        return
    }
    $node = Get-Command node -ErrorAction SilentlyContinue
    if (-not $node) { throw '[frontend] Node.js 를 찾을 수 없음 (PATH)' }
    $out = Join-Path $LogDir 'frontend.log'
    $p = Start-Detached $node.Source @((Join-Path $PSScriptRoot 'frontend-server.js'), '--port', "$FrontendPort") $Root $out
    Write-Pid 'frontend' $p.Id
    if (Wait-Http "http://127.0.0.1:$FrontendPort/" 15) {
        Write-Host "[frontend] 준비 완료  http://localhost:$FrontendPort/  (PID $($p.Id), API 는 :$BackendPort 호출)" -ForegroundColor Green
    } else {
        Write-Host "[frontend] 기동 실패 - 로그 확인: $out" -ForegroundColor Red
        Get-Content $out -Tail 20 -ErrorAction SilentlyContinue
        Remove-Pid 'frontend'
        exit 1
    }
}

if ($Target -in 'all', 'backend') { Start-Backend }
if ($Target -in 'all', 'frontend') { Start-Frontend }
Write-Host "작업 지시 화면: http://localhost:$FrontendPort/pages/workbench.html  (backend 직접: http://localhost:$BackendPort/pages/workbench.html)"
