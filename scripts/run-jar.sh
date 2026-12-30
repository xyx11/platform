#!/usr/bin/env bash
set -euo pipefail

# 启动加密后的 Spring Boot JAR。
# 用法: run-jar.sh [JAR_PATH] [SPRING_ARGS...]
# 不传 JAR_PATH 时使用发布包布局：<prefix>/current/app/mp-system.jar。

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
APP_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
JAR="${1:-$APP_ROOT/app/mp-system.jar}"
if [ $# -gt 0 ]; then
  shift
fi

JAVA_BIN="${JAVA_BIN:-java}"
command -v "$JAVA_BIN" >/dev/null 2>&1 || {
  echo "ERROR: JAVA_BIN 不可执行: $JAVA_BIN" >&2
  exit 1
}
[ -f "$JAR" ] || {
  echo "ERROR: JAR 不存在: $JAR" >&2
  exit 1
}

# ClassFinal 的 class 解密器必须通过 javaagent 启动；参数整体加引号，
# 避免密码/agent 选项被 shell 拆成多个 JVM 参数。
# JAVA_OPTS 由既有部署脚本按空格拆分，保留其兼容行为。
# shellcheck disable=SC2086
exec "$JAVA_BIN" ${JAVA_OPTS:-} -javaagent:"$JAR" -jar "$JAR" "$@"
