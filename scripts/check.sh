#!/usr/bin/env bash
# 자동 검사 (온톨로지 설계 08, 7.3). CI 서버 없이 이 PC에서 같은 단계를 실행한다.
#
#   ./scripts/check.sh              # 1~4단계: 변경을 합치기 전에
#   ./scripts/check.sh quick        # 1~2단계: DB 없이 (모든 변경)
#   ./scripts/check.sh db           # 3~4단계: 임시 Oracle (매핑·스키마·규칙이 바뀔 때)
#   ./scripts/check.sh live         # 5단계: 실행 중인 서버의 응답 시간 (정기적으로, 조회만 함)
#   ./scripts/check.sh all          # 1~5단계
#
# 1 빌드와 단위 테스트   2 정의의 상호 참조   3 임시 Oracle에 Flyway 적용   4 Oracle 시험(적재, 무결성, 동등성, CQ)   5 응답 시간(경고만)
#
# - 작업 폴더의 현재 파일을 .run/check 에 복사해서 검사한다. 실행 중인 서버의 target 폴더와 .env 의 DB는 쓰지 않는다.
# - 3~4단계는 Docker로 새 Oracle(tm-check-oracle)을 만들고 끝나면 지운다. 다른 컨테이너는 건드리지 않는다.
# - 종료 코드: 0 통과(경고 포함), 1 실패 또는 실행하지 못한 단계 있음, 2 사용법 오류
# - 로그: logs/check/
#
# 설정(환경 변수 또는 .env): FE_TYPESCRIPT_PATH (React 분석 시험), CHECK_MIN_FREE_MB (1500), CHECK_ORACLE_IMAGE, CHECK_FORKS (4),
#   CHECK_SYSTEM (newcpms, 5단계), MVN_ARGS (폐쇄망이면 -o)
set -u
. "$(dirname "${BASH_SOURCE[0]}")/tm-common.sh"

MODE="${1:-gate}"
case "$MODE" in gate|quick|db|live|all) ;; *) echo "사용법: $0 [quick|db|live|all]   (없으면 1~4단계)"; exit 2 ;; esac

WORK="$RUN_DIR/check"
LOGS="$LOG_DIR/check"
IMAGE="$(setting CHECK_ORACLE_IMAGE container-registry.oracle.com/database/free:latest)"
NAME=tm-check-oracle
CID=""
MVN=""
SUMMARY=()
FAILED=0
mkdir -p "$WORK" "$LOGS"

note() { # 단계, 결과, 내용
  SUMMARY+=("$(printf '%-4s %-9s %s' "$1" "$2" "$3")")
  echo "[$1] $2 - $3"
  case "$2" in 실패|실행못함) FAILED=1 ;; esac
}

exec 3>&1
cleanup() {
  if [ -n "$MVN" ]; then
    if [ "$IS_WIN" = 1 ]; then kill_tree "$(cat "/proc/$MVN/winpid" 2>/dev/null)"; else kill_tree "$MVN"; fi
    MVN=""
  fi
  if [ -n "$CID" ]; then
    if docker container inspect "$CID" >/dev/null 2>&1; then
      docker rm -f -v "$CID" >/dev/null 2>&1 && echo "임시 Oracle을 지웠습니다" >&3 || echo "임시 Oracle을 지우지 못했습니다: docker rm -f -v $NAME" >&3
    fi
    CID=""
  fi
  rmdir "$WORK/lock" 2>/dev/null
}

free_mb() {
  if [ "$IS_WIN" = 1 ]; then
    powershell.exe -NoProfile -Command '[int]((Get-CimInstance Win32_OperatingSystem).FreePhysicalMemory/1KB)' 2>/dev/null | tr -dc '0-9'
  elif [ -r /proc/meminfo ]; then
    awk '/^MemAvailable/ {print int($2/1024)}' /proc/meminfo
  fi
}

# 검사할 파일의 복사본. .env 를 복사하지 않으므로 시험이 .env 의 DB에 붙을 수 없다.
copy_sources() {
  mkdir -p "$WORK/backend"
  # target 도 지운다: 남겨 두면 지우거나 이름을 바꾼 클래스와 마이그레이션이 계속 쓰인다
  rm -rf "$WORK/backend/src" "$WORK/backend/.mvn" "$WORK/backend/target" "$WORK/frontend"
  cp -rp "$ROOT/backend/src" "$ROOT/backend/.mvn" "$ROOT/backend/pom.xml" "$ROOT/backend/mvnw" "$WORK/backend/" && cp -rp "$ROOT/frontend" "$WORK/frontend"
}

# Maven 실행. DB와 AI 설정은 여기서 준 것만 쓴다.
maven() { # 로그, 인자...
  local log="$1"; shift
  local ts; ts="$(setting FE_TYPESCRIPT_PATH "")"
  # shellcheck disable=SC2086
  # 뒤에서 실행하고 기다린다: 앞에서 실행하면 중단 신호를 Maven이 끝난 뒤에야 처리한다
  (cd "$WORK/backend" && exec env AI_ENABLED=false ONTOLOGY_DECISIONS_ENABLED=false FE_TYPESCRIPT_PATH="$ts" DB_URL="${T_URL:-jdbc:oracle:thin:@//127.0.0.1:1/NONE}" \
    DB_USERNAME="${T_USER:-none}" DB_PASSWORD="${T_PW:-none}" MAVEN_OPTS="${MAVEN_OPTS:--Xmx512m}" bash ./mvnw -B ${MVN_ARGS:-} test -DargLine=-Xmx768m "$@") > "$log" 2>&1 &
  MVN=$!
  wait "$MVN"; local rc=$?
  MVN=""
  return "$rc"
}

# surefire 의 마지막 집계: "실행 실패 오류 건너뜀"
counts() { grep -aE 'Tests run: [0-9]+, Failures: [0-9]+, Errors: [0-9]+, Skipped: [0-9]+ *$' "$1" | tail -1 | tr -dc '0-9,' | tr ',' ' '; }

report() { # 단계, 이름, 종료 코드, 로그, 허용하는 건너뜀(-1 제한 없음)
  local run=0 fail=0 err=0 skip=0
  read -r run fail err skip <<< "$(counts "$4")"
  if [ "$3" != 0 ] || [ "${run:-0}" = 0 ] || [ "${fail:-1}" != 0 ] || [ "${err:-1}" != 0 ]; then
    note "$1" 실패 "$2: ${run:-0}건 중 실패 ${fail:-?}, 오류 ${err:-?} (로그 ${4#"$ROOT"/})"
    grep -aE '^\[ERROR\] +[A-Za-z]+Test\.|^\[ERROR\].*\.java:\[|FlywayException|APPLICATION FAILED' "$4" | sort -u | cut -c1-300 | head -15
  elif [ "$5" -ge 0 ] && [ "$skip" -gt "$5" ]; then
    note "$1" 실패 "$2: ${skip}건이 실행되지 않음 (로그 ${4#"$ROOT"/})"
  else
    note "$1" 통과 "$2: ${run}건$([ "$skip" -gt 0 ] && echo " (건너뜀 ${skip}건)")"
  fi
}

step_unit() {
  local rc
  maven "$LOGS/1-unit.log" "-DforkCount=$(setting CHECK_FORKS 4)" -DreuseForks=true; rc=$?
  report 1 "빌드와 단위 테스트" "$rc" "$LOGS/1-unit.log" -1
}

step_definitions() {
  if ! command -v node >/dev/null 2>&1; then note 2 실행못함 "node가 필요함"; return; fi
  if (cd "$ROOT" && node scripts/check-definitions.js) > "$LOGS/2-definitions.log" 2>&1; then
    note 2 통과 "정의의 상호 참조: $(tail -1 "$LOGS/2-definitions.log")"
  else
    note 2 실패 "정의의 상호 참조 (로그 ${LOGS#"$ROOT"/}/2-definitions.log)"
    head -20 "$LOGS/2-definitions.log"
  fi
}

# 새 Oracle을 만들고 T_URL, T_USER, T_PW 를 채운다.
start_oracle() {
  local free min port end state
  if ! docker info >/dev/null 2>&1; then echo "Docker가 실행 중이 아님"; return 1; fi
  if ! docker image inspect "$IMAGE" >/dev/null 2>&1; then echo "이미지가 없음: docker pull $IMAGE"; return 1; fi
  if docker container inspect "$NAME" >/dev/null 2>&1; then echo "이전 검사의 컨테이너가 남아 있음. 확인하고 지우세요: docker rm -f -v $NAME"; return 1; fi
  min="$(setting CHECK_MIN_FREE_MB 1500)"; free="$(free_mb)"
  if [ -n "$free" ] && [ "$free" -lt "$min" ]; then echo "남은 메모리가 ${free}MB로 부족함 (필요 ${min}MB). 쓰지 않는 프로그램을 닫고 다시 실행"; return 1; fi

  # 미리 만든 DB를 푼 뒤 메모리 설정을 줄이고 시작한다: 기본값(SGA 1.5GB)은 시험에 필요하지 않다
  local boot='
    if [ -f /opt/oracle/prebuilt-oradata.tar.gz ]; then
      tar -xzf /opt/oracle/prebuilt-oradata.tar.gz -C /opt/oracle || exit 1
      echo "create pfile='"'/tmp/p.ora'"' from spfile;" | sqlplus -s / as sysdba
      sed -i -E "/sga_|pga_aggregate|pre_page_sga|db_cache|shared_pool/d" /tmp/p.ora
      printf "*.sga_target=1000M\n*.sga_max_size=1000M\n*.pga_aggregate_target=200M\n*.pre_page_sga=FALSE\n" >> /tmp/p.ora
      echo "create spfile from pfile='"'/tmp/p.ora'"';" | sqlplus -s / as sysdba
      exec /opt/oracle/startPrebuilt.sh
    fi
    exec /opt/oracle/runOracle.sh'
  CID="$NAME" # 만드는 도중에 중단해도 지우도록 먼저 적는다. 같은 이름이 없는 것은 위에서 확인했다
  MSYS_NO_PATHCONV=1 docker run -d --name "$NAME" --label testmanager.check=1 --memory 2g --memory-swap 3g --shm-size 1g -p 127.0.0.1::1521 -e TZ=Asia/Seoul --entrypoint bash "$IMAGE" -c "$boot" \
    || { echo "컨테이너를 만들지 못함"; return 1; }
  end=$((SECONDS + 240))
  while :; do
    state="$(docker inspect -f '{{.State.Status}} {{if .State.Health}}{{.State.Health.Status}}{{end}}' "$CID" 2>/dev/null)"
    case "$state" in
      "running healthy") break ;;
      running*) ;;
      *) echo "임시 Oracle이 멈춤 ($state)"; docker logs --tail 30 "$CID"; return 1 ;;
    esac
    if [ "$SECONDS" -ge "$end" ]; then echo "임시 Oracle이 240초 안에 준비되지 않음"; docker logs --tail 30 "$CID"; return 1; fi
    sleep 2
  done
  port="$(docker port "$CID" 1521/tcp | head -1 | sed 's/.*://' | tr -dc '0-9')"
  T_USER=TMCHECK
  T_PW="T$(od -An -N12 -tx1 /dev/urandom | tr -d ' \n')"
  T_URL="jdbc:oracle:thin:@//127.0.0.1:$port/FREEPDB1"
  APP_USER="$T_USER" APP_USER_PASSWORD="$T_PW" docker exec -i -e APP_USER -e APP_USER_PASSWORD "$CID" bash -s < "$ROOT/docker/oracle/setup/01_create_app_user.sh" || { echo "시험 사용자를 만들지 못함"; return 1; }
}

step_db() {
  local rc started=$SECONDS
  if ! start_oracle > "$LOGS/3-oracle.log" 2>&1; then
    note 3 실행못함 "임시 Oracle: $(grep -av '^ *$' "$LOGS/3-oracle.log" | head -1) (로그 ${LOGS#"$ROOT"/}/3-oracle.log)"
    note 4 실행못함 "3단계가 끝나지 않음"
    return
  fi
  echo "임시 Oracle 준비: $((SECONDS - started))초"
  maven "$LOGS/4-oracle-tests.log" -Dit.oracle=true '-Dtest=*OracleTest'; rc=$?
  local want got
  want="$(find "$WORK/backend/src/main/resources/db/migration" -name 'V*.sql' | wc -l | tr -d ' ')"
  got="$(printf 'set heading off feedback off pages 0\nselect count(*) from TM_FLYWAY_HISTORY where "success" = 1 and "type" = '"'SQL'"';\n' \
    | T_LOGIN="$T_USER/$T_PW@localhost/FREEPDB1" docker exec -i -e T_LOGIN "$CID" bash -c 'sqlplus -s "$T_LOGIN"' 2>/dev/null | tr -d ' \t\r' | grep -E '^[0-9]+$' | head -1)"
  if [ "$got" = "$want" ]; then
    note 3 통과 "Flyway: 마이그레이션 ${want}개 모두 적용"
  else
    note 3 실패 "Flyway: 마이그레이션 ${want}개 중 ${got:-0}개 적용 (로그 ${LOGS#"$ROOT"/}/4-oracle-tests.log)"
    grep -aE 'ORA-[0-9]+|Migration .* failed|Location *:|Line *:' "$LOGS/4-oracle-tests.log" | sort -u | cut -c1-240 | head -8
  fi
  report 4 "Oracle 시험(적재, 무결성, 동등성, CQ)" "$rc" "$LOGS/4-oracle-tests.log" 0
}

step_live() {
  local url out
  url="http://localhost:$(setting SERVER_PORT 8080)"
  if ! command -v node >/dev/null 2>&1; then note 5 실행못함 "node가 필요함"; return; fi
  out="$(node "$ROOT/scripts/check-live.js" "$url" "$(setting CHECK_SYSTEM newcpms)" 2>&1)"
  case $? in
    0) echo "$out"; note 5 통과 "$(echo "$out" | tail -1)" ;;
    1) echo "$out"; note 5 경고 "$(echo "$out" | tail -1)" ;;
    *) echo "$out"; note 5 실행못함 "$(echo "$out" | tail -1)" ;;
  esac
}

if ! mkdir "$WORK/lock" 2>/dev/null; then
  echo "다른 검사가 실행 중입니다. 아니면 $WORK/lock 폴더를 지우고 다시 실행하세요"; exit 1
fi
trap cleanup EXIT
trap 'exit 1' INT TERM
BEGAN=$SECONDS
case "$MODE" in
  live) ;;
  *) copy_sources || { note 0 실패 "검사할 파일을 복사하지 못함"; exit 1; } ;;
esac
case "$MODE" in gate|quick|all) step_definitions; step_unit ;; esac
case "$MODE" in gate|db|all) step_db ;; esac
case "$MODE" in live|all) step_live ;; esac

echo
echo "===== 검사 결과 ($((SECONDS - BEGAN))초, $(cd "$ROOT" && git rev-parse --short HEAD 2>/dev/null)$(cd "$ROOT" && [ -n "$(git status --porcelain -- backend frontend scripts docker 2>/dev/null)" ] && echo " + 커밋 전 변경")) ====="
printf '%s\n' "${SUMMARY[@]}"
[ "$FAILED" = 0 ] && echo "결과: 통과" || echo "결과: 실패"
exit "$FAILED"
