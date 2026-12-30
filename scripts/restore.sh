#!/usr/bin/env bash
set -euo pipefail

SELF_DIR="$(cd "$(dirname "$0")" && pwd)"
# shellcheck source=scripts/lib/common.sh
. "$SELF_DIR/lib/common.sh"
# shellcheck source=scripts/lib/service.sh
. "$SELF_DIR/lib/service.sh"

BACKUP=""
PREFIX="/opt/micro-platform"
START_MODE="systemd"
DROP_DB=0
DB_ONLY=0
WITH_CONFIG=0
ASSUME_YES=0

usage() {
  cat <<'USAGE'
用法: restore.sh --backup DIR [选项]
  --backup DIR      backup.sh 生成的目录（必填）
  --prefix DIR      安装目录，默认 /opt/micro-platform
  --mode MODE       systemd | process，默认 systemd
  --drop            先 DROP/CREATE 数据库再导入（推荐，需 DROP 权限）
  --db-only         只恢复数据库
  --with-config     同时恢复 conf/（会覆盖当前环境变量，谨慎）
  --yes             非交互确认
USAGE
}

while [ $# -gt 0 ]; do
  case "$1" in
    --backup) BACKUP="$2"; shift 2 ;;
    --prefix) PREFIX="$2"; shift 2 ;;
    --mode) START_MODE="$2"; shift 2 ;;
    --drop) DROP_DB=1; shift ;;
    --db-only) DB_ONLY=1; shift ;;
    --with-config) WITH_CONFIG=1; shift ;;
    --yes) ASSUME_YES=1; shift ;;
    -h|--help) usage; exit 0 ;;
    *) die "未知参数: $1" ;;
  esac
done

[ -n "$BACKUP" ] || { usage; die "--backup 必填"; }
[ -d "$BACKUP" ] || die "备份目录不存在: $BACKUP"
[ -f "$PREFIX/conf/micro-platform.env" ] || die "环境文件不存在: $PREFIX/conf/micro-platform.env"
load_env "$PREFIX/conf/micro-platform.env"
: "${DB_HOST:?}" "${DB_PORT:?}" "${DB_NAME:?}" "${DB_USERNAME:?}" "${DB_PASSWORD:?}"

require_cmd mysql
require_cmd gzip
require_cmd tar

DB_FILE=$(find "$BACKUP" -maxdepth 1 -name 'db-*.sql.gz' | head -1)
[ -n "$DB_FILE" ] || die "备份中缺少 db-*.sql.gz"
verify_sha256sums "$BACKUP"

confirm "将停止服务并恢复数据库 ${DB_NAME}（DROP=${DROP_DB}），继续？"

service_stop || true

if [ "$DROP_DB" = "1" ]; then
  log "重建数据库 $DB_NAME"
  MYSQL_PWD="$DB_PASSWORD" mysql --host="$DB_HOST" --port="$DB_PORT" --user="$DB_USERNAME" \
    -e "DROP DATABASE IF EXISTS \`$DB_NAME\`; CREATE DATABASE \`$DB_NAME\` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
fi

log "导入数据库: ${DB_FILE##*/}"
gunzip -c "$DB_FILE" | MYSQL_PWD="$DB_PASSWORD" mysql \
  --host="$DB_HOST" --port="$DB_PORT" --user="$DB_USERNAME" "$DB_NAME"

if [ "$DB_ONLY" = "0" ]; then
  FILE_TAR="$BACKUP/files.tar.gz"
  [ -f "$FILE_TAR" ] || die "备份中缺少 files.tar.gz"
  if [ "$WITH_CONFIG" = "1" ]; then
    log "恢复上传文件与配置"
    tar -xzf "$FILE_TAR" -C "$PREFIX"
  else
    log "恢复上传文件（不覆盖 conf/）"
    tar -xzf "$FILE_TAR" -C "$PREFIX" data/uploads 2>/dev/null || true
  fi
fi

START_MODE="$START_MODE" PREFIX="$PREFIX" service_start
BACKUP_VERSION=$(cat "$BACKUP/VERSION" 2>/dev/null || true)
EXPECT_ARGS=()
[ -n "$BACKUP_VERSION" ] && EXPECT_ARGS=(--expect-version "$BACKUP_VERSION")
"$PREFIX/current/scripts/healthcheck.sh" --url "http://127.0.0.1:${SERVER_PORT:-8082}" \
  "${EXPECT_ARGS[@]}" --retries 60

log "恢复完成"
