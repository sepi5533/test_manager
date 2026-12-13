#!/usr/bin/env bash
# Shared helpers of scripts/start.sh and scripts/stop.sh (Git Bash on Windows, WSL, Linux, macOS).

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
RUN_DIR="$ROOT/.run"
LOG_DIR="$ROOT/logs"

case "$(uname -s)" in
  MINGW*|MSYS*|CYGWIN*) IS_WIN=1 ;;
  *) IS_WIN=0 ;;
esac

# Value of a setting: OS environment first, then KEY=VALUE in the project .env (never sourced).
setting() {
  local name="$1" def="$2" v
  v="${!name:-}"
  if [ -z "$v" ] && [ -f "$ROOT/.env" ]; then
    v="$(grep -E "^[[:space:]]*${name}[[:space:]]*=" "$ROOT/.env" | tail -1 | sed -E 's/^[^=]*=[[:space:]]*//; s/[[:space:]]*$//; s/^"(.*)"$/\1/; s/^'"'"'(.*)'"'"'$/\1/' | tr -d '\r')"
  fi
  echo "${v:-$def}"
}

# PID listening on a TCP port (Windows PID under Git Bash), empty when free.
port_owner() {
  local port="$1"
  if [ "$IS_WIN" = 1 ]; then
    netstat -ano -p TCP 2>/dev/null | tr -d '\r' | awk -v p=":$port" '$1=="TCP" && $4=="LISTENING" && substr($2, length($2)-length(p)+1)==p {print $5; exit}'
  elif command -v lsof >/dev/null 2>&1; then
    lsof -t -iTCP:"$port" -sTCP:LISTEN 2>/dev/null | head -1
  elif command -v ss >/dev/null 2>&1; then
    ss -ltnpH "sport = :$port" 2>/dev/null | sed -nE 's/.*pid=([0-9]+).*/\1/p' | head -1
  fi
}

# Process name of a PID (lower case, no .exe).
proc_name() {
  local pid="$1"
  if [ "$IS_WIN" = 1 ]; then
    tasklist //FI "PID eq $pid" //FO CSV //NH 2>/dev/null | tr -d '\r' | head -1 | cut -d'"' -f2 | sed 's/\.exe$//I' | tr 'A-Z' 'a-z'
  else
    ps -o comm= -p "$pid" 2>/dev/null | awk -F/ '{print tolower($NF)}'
  fi
}

# Kills a process and its children.
kill_tree() {
  local pid="$1"
  if [ "$IS_WIN" = 1 ]; then
    taskkill //PID "$pid" //T //F >/dev/null 2>&1
  else
    local pgid
    pgid="$(ps -o pgid= -p "$pid" 2>/dev/null | tr -d ' ')"
    if [ -n "$pgid" ] && [ "$pgid" = "$pid" ]; then
      kill -TERM -- "-$pgid" 2>/dev/null
    else
      pkill -TERM -P "$pid" 2>/dev/null
      kill -TERM "$pid" 2>/dev/null
    fi
    sleep 2
    kill -0 "$pid" 2>/dev/null && kill -KILL "$pid" 2>/dev/null
  fi
}

read_pid() { [ -f "$RUN_DIR/$1.pid" ] && tr -dc '0-9' < "$RUN_DIR/$1.pid"; }
write_pid() { mkdir -p "$RUN_DIR"; echo "$2" > "$RUN_DIR/$1.pid"; }
remove_pid() { rm -f "$RUN_DIR/$1.pid"; }

pid_alive() {
  local pid="$1"
  [ -n "$pid" ] || return 1
  if [ "$IS_WIN" = 1 ]; then
    tasklist //FI "PID eq $pid" //NH 2>/dev/null | grep -q " $pid "
  else
    kill -0 "$pid" 2>/dev/null
  fi
}

# Waits until a URL answers (status < 500); returns 1 on timeout.
wait_http() {
  local url="$1" seconds="$2" end=$((SECONDS + $2)) code
  while [ "$SECONDS" -lt "$end" ]; do
    code="$(curl -s -o /dev/null -w '%{http_code}' --max-time 3 "$url" 2>/dev/null)"
    if [ -n "$code" ] && [ "$code" != "000" ] && [ "$code" -lt 500 ]; then return 0; fi
    sleep 2
  done
  return 1
}
