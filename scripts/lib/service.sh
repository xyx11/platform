#!/usr/bin/env bash
# Service management for systemd and process modes.
# Callers must source common.sh first and set PREFIX/START_MODE.

SERVICE_NAME="${SERVICE_NAME:-micro-platform}"

service_pid_file() { printf '%s/run/%s.pid\n' "$PREFIX" "$SERVICE_NAME"; }
service_log_file() { printf '%s/logs/app.log\n' "$PREFIX"; }

service_is_running_process() {
  local pid_file pid
  pid_file=$(service_pid_file)
  [ -f "$pid_file" ] || return 1
  pid=$(cat "$pid_file" 2>/dev/null || true)
  [ -n "$pid" ] && kill -0 "$pid" 2>/dev/null
}

service_start_process() {
  local env_file="$PREFIX/conf/micro-platform.env"
  load_env "$env_file"
  local java_bin="${JAVA_BIN:-java}"
  command -v "$java_bin" >/dev/null 2>&1 || die "JAVA_BIN 不可执行: $java_bin"
  mkdir -p "$PREFIX/run" "$PREFIX/logs"
  if service_is_running_process; then
    log "进程已在运行: PID $(cat "$(service_pid_file)")"
    return 0
  fi
  log "以 process 模式启动 $SERVICE_NAME"
  (
    cd "$PREFIX" || die "无法进入 $PREFIX"
    # run-jar.sh 负责添加 ClassFinal javaagent；不能直接用 java -jar。
    # upgrade.sh 在 FD 9 上持有升级锁；关闭子进程副本，避免服务长期占用锁，
    # 导致后续升级一直报“已有升级在执行”。父 shell 仍继续持有锁。
    nohup "$PREFIX/current/scripts/run-jar.sh" \
      >>"$(service_log_file)" 2>&1 9>&- &
    echo $! >"$(service_pid_file)"
  )
  sleep 1
  service_is_running_process || die "进程启动失败，查看 $(service_log_file)"
  log "已启动: PID $(cat "$(service_pid_file)")"
}

service_stop_process() {
  if ! service_is_running_process; then
    log "进程未运行"
    rm -f "$(service_pid_file)"
    return 0
  fi
  local pid
  pid=$(cat "$(service_pid_file)")
  log "停止进程 PID $pid"
  kill "$pid" 2>/dev/null || true
  for _ in $(seq 1 30); do
    kill -0 "$pid" 2>/dev/null || { rm -f "$(service_pid_file)"; return 0; }
    sleep 1
  done
  warn "进程未在 30 秒内退出，强制终止"
  kill -9 "$pid" 2>/dev/null || true
  rm -f "$(service_pid_file)"
}

service_status_process() {
  if service_is_running_process; then
    log "running (PID $(cat "$(service_pid_file)"))"
    return 0
  fi
  log "stopped"
  return 3
}

service_start_systemd() {
  require_cmd systemctl
  systemctl start "$SERVICE_NAME"
}

service_stop_systemd() {
  require_cmd systemctl
  systemctl stop "$SERVICE_NAME"
}

service_status_systemd() {
  require_cmd systemctl
  systemctl is-active --quiet "$SERVICE_NAME" && { log "running (systemd)"; return 0; }
  log "stopped (systemd)"
  return 3
}

service_start() {
  case "${START_MODE:-systemd}" in
    systemd) service_start_systemd ;;
    process) service_start_process ;;
    *) die "未知 START_MODE: ${START_MODE:-}" ;;
  esac
}

service_stop() {
  case "${START_MODE:-systemd}" in
    systemd) service_stop_systemd ;;
    process) service_stop_process ;;
    *) die "未知 START_MODE: ${START_MODE:-}" ;;
  esac
}

service_restart() {
  service_stop
  service_start
}

service_status() {
  case "${START_MODE:-systemd}" in
    systemd) service_status_systemd ;;
    process) service_status_process ;;
    *) die "未知 START_MODE: ${START_MODE:-}" ;;
  esac
}
