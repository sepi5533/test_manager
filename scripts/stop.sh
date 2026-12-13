#!/usr/bin/env bash
# Test Manager backend / frontend 서버 중지 (VS Code 터미널: Git Bash · WSL, Linux, macOS).
#
#   ./scripts/stop.sh            # 둘 다
#   ./scripts/stop.sh backend
#   ./scripts/stop.sh frontend
#
# .run/{backend,frontend}.pid 의 프로세스(트리)를 종료하고, 남아 있으면 포트를 점유한 java / node / python
# 프로세스를 종료한다. 다른 프로그램이 같은 포트를 쓰면 종료하지 않고 알린다.
set -u
. "$(dirname "${BASH_SOURCE[0]}")/tm-common.sh"

TARGET="${1:-all}"
case "$TARGET" in all|backend|frontend) ;; *) echo "사용법: $0 [all|backend|frontend]"; exit 2 ;; esac
BACKEND_PORT="$(setting SERVER_PORT 8080)"
FRONTEND_PORT="$(setting FRONTEND_PORT 5510)"

stop_one() {
  local name="$1" port="$2" allowed="$3" stopped=0 saved owner pname
  saved="$(read_pid "$name")"
  if [ -n "$saved" ] && kill -0 "$saved" 2>/dev/null; then
    # under Git Bash this is the MSYS pid of the wrapper; the Windows java/node is caught by the port below
    if [ "$IS_WIN" = 1 ]; then kill "$saved" 2>/dev/null; else kill_tree "$saved"; fi
    echo "[$name] PID $saved 종료"
    stopped=1
  fi
  remove_pid "$name"
  sleep 1
  owner="$(port_owner "$port")"
  if [ -n "$owner" ]; then
    pname="$(proc_name "$owner")"
    if echo " $allowed " | grep -q " $pname "; then
      kill_tree "$owner"
      echo "[$name] 포트 $port 점유 프로세스 $pname (PID $owner) 종료"
      stopped=1
    else
      echo "[$name] 포트 $port 를 ${pname:-?} (PID $owner) 가 사용 중 - 직접 확인하세요 (종료하지 않음)"
    fi
  fi
  [ "$stopped" = 1 ] || echo "[$name] 실행 중이 아님"
}

if [ "$TARGET" = all ] || [ "$TARGET" = frontend ]; then stop_one frontend "$FRONTEND_PORT" "node python3 python"; fi
if [ "$TARGET" = all ] || [ "$TARGET" = backend ]; then stop_one backend "$BACKEND_PORT" "java javaw"; fi
exit 0
