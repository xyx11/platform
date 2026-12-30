#!/usr/bin/env bash
set -euo pipefail

SELF_DIR="$(cd "$(dirname "$0")" && pwd)"
# shellcheck source=scripts/lib/common.sh
. "$SELF_DIR/lib/common.sh"
# shellcheck source=scripts/lib/service.sh
. "$SELF_DIR/lib/service.sh"

ACTION=""
PREFIX="/opt/micro-platform"
START_MODE="systemd"

usage() {
  cat <<'USAGE'
用法: service.sh <start|stop|restart|status> [选项]
  --prefix DIR       安装目录，默认 /opt/micro-platform
  --mode MODE        systemd | process，默认 systemd
USAGE
}

[ $# -gt 0 ] || { usage; exit 2; }
ACTION="$1"; shift
while [ $# -gt 0 ]; do
  case "$1" in
    --prefix) PREFIX="$2"; shift 2 ;;
    --mode) START_MODE="$2"; shift 2 ;;
    -h|--help) usage; exit 0 ;;
    *) die "未知参数: $1" ;;
  esac
done

[ -d "$PREFIX" ] || die "安装目录不存在: $PREFIX"

case "$ACTION" in
  start|stop|restart|status)
    "service_${ACTION}"
    ;;
  *) die "未知动作: $ACTION" ;;
esac
