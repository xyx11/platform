#!/usr/bin/env bash
set -euo pipefail

SELF_DIR="$(cd "$(dirname "$0")" && pwd)"
# shellcheck source=scripts/lib/common.sh
. "$SELF_DIR/lib/common.sh"

PACKAGE=""
DB_HOST="127.0.0.1"
DB_PORT="3306"
DB_USER="root"
DB_PASSWORD="${DB_PASSWORD:-}"
REDIS_HOST="127.0.0.1"
REDIS_PORT="6379"
PORT="18085"

usage() {
  cat <<'USAGE'
用法: smoke-delivery.sh --package FILE --db-password PASS [选项]
  --db-host/--db-port/--db-user/--db-password
  --redis-host/--redis-port
  --port PORT                默认 18085
USAGE
}

while [ $# -gt 0 ]; do
  case "$1" in
    --package) PACKAGE="$2"; shift 2 ;;
    --db-host) DB_HOST="$2"; shift 2 ;;
    --db-port) DB_PORT="$2"; shift 2 ;;
    --db-user) DB_USER="$2"; shift 2 ;;
    --db-password) DB_PASSWORD="$2"; shift 2 ;;
    --redis-host) REDIS_HOST="$2"; shift 2 ;;
    --redis-port) REDIS_PORT="$2"; shift 2 ;;
    --port) PORT="$2"; shift 2 ;;
    -h|--help) usage; exit 0 ;;
    *) die "未知参数: $1" ;;
  esac
done

[ -n "$PACKAGE" ] || { usage; die "--package 必填"; }
[ -f "$PACKAGE" ] || die "发布包不存在: $PACKAGE"
[ -n "$DB_PASSWORD" ] || die "需要 --db-password"
[ -n "${JAVA_HOME:-}" ] || die "需要 JAVA_HOME=JDK17"
require_cmd mysql
require_cmd curl

DB_NAME="micro_platform_smoke_$$"
PREFIX=$(mktemp -d /tmp/mp-delivery.XXXXXX)
VERSION=$(tar -xzOf "$PACKAGE" ./VERSION 2>/dev/null || tar -xzOf "$PACKAGE" VERSION)
export DB_PASSWORD

cleanup() {
  if [ -d "$PREFIX" ]; then
    "$PREFIX/current/scripts/service.sh" stop --prefix "$PREFIX" --mode process >/dev/null 2>&1 || true
  fi
  MYSQL_PWD="$DB_PASSWORD" mysql --host="$DB_HOST" --port="$DB_PORT" --user="$DB_USER" \
    -e "DROP DATABASE IF EXISTS \`$DB_NAME\`" >/dev/null 2>&1 || true
  rm -rf "$PREFIX"
}
trap cleanup EXIT

mysql_cmd() {
  MYSQL_PWD="$DB_PASSWORD" mysql --host="$DB_HOST" --port="$DB_PORT" --user="$DB_USER" "$@"
}

log "创建冒烟数据库 $DB_NAME"
mysql_cmd -e "DROP DATABASE IF EXISTS \`$DB_NAME\`; CREATE DATABASE \`$DB_NAME\` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"

log "安装到 $PREFIX"
"$SELF_DIR/install.sh" --package "$PACKAGE" --prefix "$PREFIX" --port "$PORT" \
  --start-mode process --skip-nginx --yes \
  --db-host "$DB_HOST" --db-port "$DB_PORT" --db-name "$DB_NAME" --db-user "$DB_USER" \
  --redis-host "$REDIS_HOST" --redis-port "$REDIS_PORT" \
  --java "$JAVA_HOME/bin/java"

"$PREFIX/current/scripts/healthcheck.sh" --url "http://127.0.0.1:$PORT" \
  --expect-version "$VERSION" --retries 60

BACKUP="$PREFIX/backup/smoke-$(date '+%Y%m%d-%H%M%S')"
log "备份到 $BACKUP"
"$PREFIX/current/scripts/backup.sh" --prefix "$PREFIX" --out "$BACKUP"

log "恢复数据库/文件"
"$PREFIX/current/scripts/restore.sh" --backup "$BACKUP" --prefix "$PREFIX" \
  --mode process --yes --drop --db-only
"$PREFIX/current/scripts/healthcheck.sh" --url "http://127.0.0.1:$PORT" \
  --expect-version "$VERSION" --retries 30

log "同版本升级演练（健康检查失败注入，应回滚）"
if "$PREFIX/current/scripts/upgrade.sh" --package "$PACKAGE" --prefix "$PREFIX" \
    --mode process --yes --allow-same-version \
    --health-url "http://127.0.0.1:9/actuator/health"; then
  die "回滚注入未生效：升级不应成功"
fi
"$PREFIX/current/scripts/healthcheck.sh" --url "http://127.0.0.1:$PORT" \
  --expect-version "$VERSION" --retries 30

log "同版本升级演练（正常路径）"
"$PREFIX/current/scripts/upgrade.sh" --package "$PACKAGE" --prefix "$PREFIX" \
  --mode process --yes --allow-same-version
"$PREFIX/current/scripts/healthcheck.sh" --url "http://127.0.0.1:$PORT" \
  --expect-version "$VERSION" --retries 30

log "交付脚本冒烟通过: $VERSION"
