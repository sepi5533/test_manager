#!/usr/bin/env bash
# Test Manager backend / frontend 서버 기동 (VS Code 터미널: Git Bash · WSL, Linux, macOS).
#
#   ./scripts/start.sh                  # backend + frontend
#   ./scripts/start.sh backend          # backend 만
#   ./scripts/start.sh frontend
#   SPRING_PROFILE=prod NO_WAIT=1 ./scripts/start.sh backend
#
# backend : backend/mvnw spring-boot:run (기본 프로파일 local, 포트 SERVER_PORT 또는 8080)
#           local 프로파일은 frontend 폴더도 서빙하므로 http://localhost:8080/ 로도 화면을 볼 수 있다.
# frontend: node scripts/frontend-server.js (포트 FRONTEND_PORT 또는 5510, Live Server 대체)
#           node 가 없으면 python3 -m http.server 로 대체한다.
# 로그    : logs/backend.log, logs/frontend.log  /  PID: .run/*.pid  /  중지: ./scripts/stop.sh
set -u
. "$(dirname "${BASH_SOURCE[0]}")/tm-common.sh"

TARGET="${1:-all}"
case "$TARGET" in all|backend|frontend) ;; *) echo "사용법: $0 [all|backend|frontend]"; exit 2 ;; esac
PROFILE="${SPRING_PROFILE:-local}"
BACKEND_PORT="$(setting SERVER_PORT 8080)"
FRONTEND_PORT="$(setting FRONTEND_PORT 5510)"
WAIT_SECONDS="${WAIT_SECONDS:-240}"
mkdir -p "$LOG_DIR"

start_backend() {
  local owner pid
  owner="$(port_owner "$BACKEND_PORT")"
  if [ -n "$owner" ]; then
    echo "[backend] 포트 $BACKEND_PORT 사용 중 (PID $owner) - 이미 실행 중이면 ./scripts/stop.sh backend 후 다시 실행"
    return 0
  fi
  if ! command -v java >/dev/null 2>&1 && [ -z "${JAVA_HOME:-}" ]; then
    echo "[backend] Java(JDK 17+)를 찾을 수 없음 - JAVA_HOME 또는 PATH 설정 필요"; return 1
  fi
  cd "$ROOT/backend" || return 1
  chmod +x mvnw 2>/dev/null
  if command -v setsid >/dev/null 2>&1; then
    setsid nohup ./mvnw spring-boot:run "-Dspring-boot.run.profiles=$PROFILE" "-Dspring-boot.run.arguments=--server.port=$BACKEND_PORT" \
      > "$LOG_DIR/backend.log" 2>&1 < /dev/null &
  else
    nohup ./mvnw spring-boot:run "-Dspring-boot.run.profiles=$PROFILE" "-Dspring-boot.run.arguments=--server.port=$BACKEND_PORT" \
      > "$LOG_DIR/backend.log" 2>&1 < /dev/null &
  fi
  pid=$!
  cd "$ROOT" || return 1
  write_pid backend "$pid"
  echo "[backend] 기동 시작 PID $pid (profile=$PROFILE, port=$BACKEND_PORT) - 로그 $LOG_DIR/backend.log"
  if [ -z "${NO_WAIT:-}" ]; then
    echo "[backend] 기동 대기 (최대 ${WAIT_SECONDS}초) ..."
    if wait_http "http://localhost:$BACKEND_PORT/api/system/ping" "$WAIT_SECONDS"; then
      echo "[backend] 준비 완료  http://localhost:$BACKEND_PORT/"
    elif ! kill -0 "$pid" 2>/dev/null; then
      echo "[backend] 기동 실패 - 로그:"; tail -30 "$LOG_DIR/backend.log"; remove_pid backend; return 1
    else
      echo "[backend] 아직 응답 없음 - 계속 기동 중일 수 있음. 로그: $LOG_DIR/backend.log"
    fi
  fi
}

start_frontend() {
  local owner pid
  owner="$(port_owner "$FRONTEND_PORT")"
  if [ -n "$owner" ]; then
    echo "[frontend] 포트 $FRONTEND_PORT 사용 중 (PID $owner) - VS Code Live Server 가 켜져 있으면 끄거나 FRONTEND_PORT 지정"
    return 0
  fi
  if command -v node >/dev/null 2>&1; then
    nohup node "$ROOT/scripts/frontend-server.js" --port "$FRONTEND_PORT" > "$LOG_DIR/frontend.log" 2>&1 < /dev/null &
  elif command -v python3 >/dev/null 2>&1; then
    nohup python3 -m http.server "$FRONTEND_PORT" --bind 127.0.0.1 --directory "$ROOT/frontend" > "$LOG_DIR/frontend.log" 2>&1 < /dev/null &
  else
    echo "[frontend] node 또는 python3 가 필요함"; return 1
  fi
  pid=$!
  write_pid frontend "$pid"
  if wait_http "http://127.0.0.1:$FRONTEND_PORT/" 15; then
    echo "[frontend] 준비 완료  http://localhost:$FRONTEND_PORT/  (PID $pid, API 는 :$BACKEND_PORT 호출)"
  else
    echo "[frontend] 기동 실패 - 로그:"; tail -20 "$LOG_DIR/frontend.log"; remove_pid frontend; return 1
  fi
}

rc=0
if [ "$TARGET" = all ] || [ "$TARGET" = backend ]; then start_backend || rc=1; fi
if [ "$TARGET" = all ] || [ "$TARGET" = frontend ]; then start_frontend || rc=1; fi
echo "작업 지시 화면: http://localhost:$FRONTEND_PORT/pages/workbench.html  (backend 직접: http://localhost:$BACKEND_PORT/pages/workbench.html)"
exit $rc
