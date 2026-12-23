#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
if (( $# )); then
    echo "Dùng ./scripts/deploy.sh để triển khai ứng dụng. Chạy Certbot riêng trên VPS." >&2
    exit 2
fi

docker compose config --quiet
scheme=$(docker compose config --environment | sed -n 's/^PUBLIC_SCHEME=//p')
if [[ ${scheme:-https} != https && $scheme != http ]]; then
    echo "PUBLIC_SCHEME chỉ nhận http hoặc https." >&2
    exit 1
fi
docker compose up -d --build --wait --wait-timeout 240
docker compose ps
