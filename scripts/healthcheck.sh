#!/usr/bin/env bash
set -euo pipefail

SELF_DIR="$(cd "$(dirname "$0")" && pwd)"
# shellcheck source=scripts/lib/common.sh
. "$SELF_DIR/lib/common.sh"

URL="${HEALTH_URL:-http://127.0.0.1:8082}"
EXPECT_VERSION=""
RETRIES=30
INTERVAL=2

usage() {
  cat <<'USAGE'
用法: healthcheck.sh [选项]
  --url URL            应用基地址，默认 http://127.0.0.1:8082
  --expect-version V   期望的 /actuator/info build.version
  --retries N          重试次数，默认 30
  --interval S         重试间隔秒，默认 2
USAGE
}

while [ $# -gt 0 ]; do
  case "$1" in
    --url) URL="$2"; shift 2 ;;
    --expect-version) EXPECT_VERSION="$2"; shift 2 ;;
    --retries) RETRIES="$2"; shift 2 ;;
    --interval) INTERVAL="$2"; shift 2 ;;
    -h|--help) usage; exit 0 ;;
    *) die "未知参数: $1" ;;
  esac
done

require_cmd curl
URL="${URL%/}"
case "$URL" in
  */actuator/health) URL="${URL%/actuator/health}" ;;
  */actuator/info) URL="${URL%/actuator/info}" ;;
esac

health=""
for _ in $(seq 1 "$RETRIES"); do
  if health=$(curl -fsS --max-time 5 "$URL/actuator/health" 2>/dev/null); then
    if printf '%s' "$health" | grep -q '"status"[[:space:]]*:[[:space:]]*"UP"'; then
      break
    fi
  fi
  health=""
  sleep "$INTERVAL"
done
[ -n "$health" ] || die "健康检查失败: $URL/actuator/health"

info=$(curl -fsS --max-time 5 "$URL/actuator/info") || die "无法读取 /actuator/info"
# /actuator/info 还包含 Flowable 的 version，必须只取 build.version
build_json=$(printf '%s' "$info" | tr -d '\n' | grep -o '"build"[[:space:]]*:[[:space:]]*{[^}]*}' | head -1)
[ -n "$build_json" ] || die "无法从 /actuator/info 解析 build 信息"
version=$(printf '%s' "$build_json" | sed -n 's/.*"version"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p' | head -1)
[ -n "$version" ] || die "无法从 /actuator/info 解析构建版本"

if [ -n "$EXPECT_VERSION" ] && [ "$version" != "$EXPECT_VERSION" ]; then
  die "版本不匹配：期望 ${EXPECT_VERSION}，实际 ${version}"
fi

log "健康检查通过: status=UP version=$version"
