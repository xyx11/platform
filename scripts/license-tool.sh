#!/usr/bin/env bash
set -euo pipefail

# 离线 License 工具：RSA 2048 + SHA256。
# 私钥只应保存在签发机器，不要进入仓库/发布包。

usage() {
  cat <<'USAGE'
用法:
  license-tool.sh keygen --out DIR
  license-tool.sh sign --key private.pem --payload payload.json --out license.json
USAGE
}

require_openssl() {
  command -v openssl >/dev/null 2>&1 || { echo "需要 openssl" >&2; exit 1; }
}

ACTION="${1:-}"
shift || true

case "$ACTION" in
  keygen)
    OUT=""
    while [ $# -gt 0 ]; do
      case "$1" in
        --out) OUT="$2"; shift 2 ;;
        *) echo "未知参数: $1" >&2; usage; exit 2 ;;
      esac
    done
    [ -n "$OUT" ] || { usage; exit 2; }
    mkdir -p "$OUT"
    require_openssl
    openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out "$OUT/private.pem"
    openssl pkey -in "$OUT/private.pem" -pubout -outform DER -out "$OUT/public.der"
    PUBLIC_B64=$(openssl base64 -A -in "$OUT/public.der" | tr -d '\n')
    echo "private key: $OUT/private.pem"
    echo "public key : $OUT/public.der"
    echo "LICENSE_PUBLIC_KEY=$PUBLIC_B64"
    ;;
  sign)
    KEY=""; PAYLOAD=""; OUT=""
    while [ $# -gt 0 ]; do
      case "$1" in
        --key) KEY="$2"; shift 2 ;;
        --payload) PAYLOAD="$2"; shift 2 ;;
        --out) OUT="$2"; shift 2 ;;
        *) echo "未知参数: $1" >&2; usage; exit 2 ;;
      esac
    done
    [ -n "$KEY" ] && [ -n "$PAYLOAD" ] && [ -n "$OUT" ] || { usage; exit 2; }
    [ -f "$KEY" ] || { echo "私钥不存在: $KEY" >&2; exit 1; }
    [ -f "$PAYLOAD" ] || { echo "payload 不存在: $PAYLOAD" >&2; exit 1; }
    require_openssl
    command -v python3 >/dev/null 2>&1 || { echo "需要 python3" >&2; exit 1; }
    TMP=$(mktemp)
    trap 'rm -f "$TMP"' EXIT
    openssl dgst -sha256 -sign "$KEY" -out "$TMP" "$PAYLOAD"
    python3 - "$PAYLOAD" "$TMP" "$OUT" <<'PY'
import base64, json, sys
payload = open(sys.argv[1], 'rb').read()
signature = open(sys.argv[2], 'rb').read()
with open(sys.argv[3], 'w', encoding='utf-8') as f:
    json.dump({
        "payload": base64.b64encode(payload).decode(),
        "signature": base64.b64encode(signature).decode(),
    }, f, ensure_ascii=False, indent=2)
PY
    echo "license: $OUT"
    ;;
  *)
    usage
    exit 2
    ;;
esac

require_openssl() {
  command -v openssl >/dev/null 2>&1 || { echo "需要 openssl" >&2; exit 1; }
}
