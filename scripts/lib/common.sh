#!/usr/bin/env bash
# Shared helpers for micro-platform delivery scripts.
# All callers use `set -euo pipefail`; this file only defines functions.

log()  { printf '[%s] %s\n' "$(date '+%Y-%m-%d %H:%M:%S')" "$*"; }
warn() { printf '[%s] WARN: %s\n' "$(date '+%Y-%m-%d %H:%M:%S')" "$*" >&2; }
die()  { printf '[%s] ERROR: %s\n' "$(date '+%Y-%m-%d %H:%M:%S')" "$*" >&2; exit 1; }

require_cmd() {
  command -v "$1" >/dev/null 2>&1 || die "缺少命令: $1"
}

require_root() {
  [ "$(id -u)" -eq 0 ] || die "该操作需要 root（或使用 --prefix 到可写目录并选择 process 模式）"
}

confirm() {
  local prompt="${1:-继续？}"
  if [ "${ASSUME_YES:-0}" = "1" ]; then
    return 0
  fi
  read -r -p "$prompt [y/N] " answer
  case "$answer" in
    y|Y|yes|YES) return 0 ;;
    *) die "已取消" ;;
  esac
}

sha256_file() {
  local file="$1"
  if command -v sha256sum >/dev/null 2>&1; then
    sha256sum "$file" | awk '{print $1}'
  elif command -v shasum >/dev/null 2>&1; then
    shasum -a 256 "$file" | awk '{print $1}'
  else
    die "缺少 sha256sum/shasum"
  fi
}

# systemd EnvironmentFile / bash 都可解析的转义
env_quote() {
  local value="$1"
  value=${value//\\/\\\\}
  value=${value//\"/\\\"}
  value=${value//\$/\\$}
  value=${value//\`/\\\`}
  printf '"%s"' "$value"
}

write_env_line() {
  local file="$1" key="$2" value="$3"
  printf '%s=%s\n' "$key" "$(env_quote "$value")" >>"$file"
}

load_env() {
  local file="$1"
  [ -f "$file" ] || die "环境文件不存在: $file"
  set -a
  # shellcheck disable=SC1090
  . "$file"
  set +a
}

check_disk_space() {
  local path="$1" required_mb="${2:-1024}"
  mkdir -p "$path"
  local available_mb
  available_mb=$(df -Pm "$path" | awk 'NR==2 {print $4}')
  [ -n "$available_mb" ] || die "无法读取磁盘空间: $path"
  if [ "$available_mb" -lt "$required_mb" ]; then
    die "磁盘空间不足：$path 可用 ${available_mb}MB，至少需要 ${required_mb}MB"
  fi
}

wait_for_http() {
  local url="$1" expected="${2:-}" retries="${3:-60}" interval="${4:-2}"
  local attempt=1 body
  while [ "$attempt" -le "$retries" ]; do
    if body=$(curl -fsS --max-time 5 "$url" 2>/dev/null); then
      if [ -z "$expected" ] || printf '%s' "$body" | grep -q "$expected"; then
        printf '%s' "$body"
        return 0
      fi
    fi
    sleep "$interval"
    attempt=$((attempt + 1))
  done
  return 1
}

verify_sha256sums() {
  local dir="$1"
  [ -f "$dir/SHA256SUMS" ] || die "缺少 SHA256SUMS: $dir"
  if command -v sha256sum >/dev/null 2>&1; then
    (cd "$dir" && sha256sum -c SHA256SUMS >/dev/null)
  elif command -v shasum >/dev/null 2>&1; then
    (cd "$dir" && shasum -a 256 -c SHA256SUMS >/dev/null)
  else
    die "缺少 sha256sum/shasum"
  fi
}

# Keep the current release plus the newest (keep - 1) other releases.
# Order by directory mtime so retention follows actual release activity rather
# than lexicographic version names (for example same-version replays).
prune_releases() {
  local prefix="$1"
  local keep="${2:-3}"
  local current_real dir dir_real kept=0
  [ "$keep" -ge 1 ] || die "KEEP_RELEASES 必须 >= 1"
  [ -d "$prefix/current" ] || return 0
  current_real=$(cd "$prefix/current" && pwd -P) || return 0
  while IFS= read -r dir; do
    [ -d "$dir" ] || continue
    dir_real=$(cd "$dir" && pwd -P) || continue
    [ "$dir_real" = "$current_real" ] && continue
    if [ "$kept" -lt $((keep - 1)) ]; then
      kept=$((kept + 1))
      continue
    fi
    log "清理旧版本: ${dir##*/}"
    rm -rf -- "$dir"
  done < <(ls -1dt "$prefix"/releases/* 2>/dev/null || true)
}
