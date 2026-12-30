#!/usr/bin/env bash
set -euo pipefail

SELF_DIR="$(cd "$(dirname "$0")" && pwd)"
# shellcheck source=scripts/lib/common.sh
. "$SELF_DIR/lib/common.sh"

PREFIX="/opt/micro-platform"
OUT=""
RETENTION_DAYS=14
WITH_APP=0

usage() {
  cat <<'USAGE'
用法: backup.sh [选项]
  --prefix DIR          安装目录，默认 /opt/micro-platform
  --out DIR             备份输出目录；默认 <prefix>/backup/backup-<时间>
  --retention-days N    清理超过 N 天的 backup-* 目录，默认 14；0 不清理
  --with-app            额外备份当前 app/ 与 frontend/
USAGE
}

while [ $# -gt 0 ]; do
  case "$1" in
    --prefix) PREFIX="$2"; shift 2 ;;
    --out) OUT="$2"; shift 2 ;;
    --retention-days) RETENTION_DAYS="$2"; shift 2 ;;
    --with-app) WITH_APP=1; shift ;;
    -h|--help) usage; exit 0 ;;
    *) die "未知参数: $1" ;;
  esac
done

[ -d "$PREFIX" ] || die "安装目录不存在: $PREFIX"
load_env "$PREFIX/conf/micro-platform.env"
: "${DB_HOST:?}" "${DB_PORT:?}" "${DB_NAME:?}" "${DB_USERNAME:?}" "${DB_PASSWORD:?}"

require_cmd mysqldump
require_cmd gzip
require_cmd tar

umask 077
STAMP=$(date '+%Y%m%d-%H%M%S')
if [ -z "$OUT" ]; then
  OUT="$PREFIX/backup/backup-$STAMP"
fi
mkdir -p "$OUT"
[ -z "$(ls -A "$OUT" 2>/dev/null)" ] || die "备份目录非空: $OUT"

log "备份数据库 $DB_NAME@$DB_HOST:$DB_PORT"
DB_FILE="$OUT/db-$DB_NAME.sql.gz"
MYSQL_PWD="$DB_PASSWORD" mysqldump \
  --host="$DB_HOST" --port="$DB_PORT" --user="$DB_USERNAME" \
  --single-transaction --quick --routines --triggers --events \
  --set-gtid-purged=OFF --no-tablespaces --default-character-set=utf8mb4 \
  "$DB_NAME" | gzip -9 >"$DB_FILE"
[ -s "$DB_FILE" ] || die "数据库备份为空"

log "备份上传文件与配置"
TAR_ITEMS=(conf data/uploads)
tar -czf "$OUT/files.tar.gz" -C "$PREFIX" "${TAR_ITEMS[@]}"
cp "$PREFIX/current/VERSION" "$OUT/VERSION" 2>/dev/null || true
if [ "$WITH_APP" = "1" ]; then
  tar -czf "$OUT/app.tar.gz" -C "$PREFIX/current" app frontend 2>/dev/null || true
fi

VERSION=$(cat "$PREFIX/current/VERSION" 2>/dev/null || echo "unknown")
cat >"$OUT/manifest.json" <<JSON
{
  "version": "${VERSION}",
  "createdAt": "$(date -u '+%Y-%m-%dT%H:%M:%SZ')",
  "database": "${DB_FILE##*/}",
  "files": "files.tar.gz",
  "dbHost": "${DB_HOST}",
  "dbName": "${DB_NAME}"
}
JSON

(
  cd "$OUT"
  : >SHA256SUMS
  find . -type f ! -name SHA256SUMS -print0 | sort -z | while IFS= read -r -d '' file; do
    printf '%s  %s\n' "$(sha256_file "$file")" "${file#./}" >>SHA256SUMS
  done
)
chmod 600 "$OUT"/* 2>/dev/null || true
chmod 700 "$OUT"

if [ "$RETENTION_DAYS" -gt 0 ]; then
  find "$(dirname "$OUT")" -maxdepth 1 -type d -name 'backup-*' -mtime +"$RETENTION_DAYS" \
    -exec rm -rf {} + 2>/dev/null || true
fi

log "备份完成: $OUT"
