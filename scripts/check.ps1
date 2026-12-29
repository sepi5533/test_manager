<#
.SYNOPSIS
  자동 검사 (온톨로지 설계 08, 7.3). Git Bash로 scripts/check.sh 를 실행한다. 단계와 설정은 check.sh 의 설명을 본다.

.EXAMPLE
  powershell -ExecutionPolicy Bypass -File scripts\check.ps1          # 1~4단계
  .\scripts\check.ps1 quick                                           # DB 없이 1~2단계
  .\scripts\check.ps1 live                                            # 실행 중인 서버의 응답 시간
#>
param(
    [ValidateSet('gate', 'quick', 'db', 'live', 'all')]
    [string]$Mode = 'gate'
)
$ErrorActionPreference = 'Stop'
# System32 의 bash.exe 는 WSL 이라 쓰지 않는다
$git = Get-Command git -ErrorAction SilentlyContinue
$candidates = @()
if ($git) { $candidates += Join-Path (Split-Path (Split-Path $git.Source)) 'bin\bash.exe' }
$candidates += "$env:ProgramFiles\Git\bin\bash.exe", "$env:LOCALAPPDATA\Programs\Git\bin\bash.exe"
$bash = $candidates | Where-Object { Test-Path $_ } | Select-Object -First 1
if (-not $bash) { Write-Host 'Git Bash를 찾을 수 없음 - Git for Windows 설치 필요' -ForegroundColor Red; exit 2 }
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
& $bash (Join-Path $PSScriptRoot 'check.sh') $Mode
exit $LASTEXITCODE
