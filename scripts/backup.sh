#!/usr/bin/env bash
set -euo pipefail
umask 077
cd "$(dirname "$0")/.."
mkdir -p backups
dir=$(mktemp -d "backups/$(date -u +%Y%m%dT%H%M%SZ)-XXXXXX")
docker compose exec -T db sh -ec '
    export MYSQL_PWD="$MYSQL_ROOT_PASSWORD"
    exec mysqldump --single-transaction --quick --no-tablespaces --set-gtid-purged=OFF "$MYSQL_DATABASE"
' | gzip > "$dir/rental_home.sql.gz"
docker compose exec -T api tar -czf - -C /data/upload . > "$dir/uploads.tar.gz"
gzip -t "$dir/rental_home.sql.gz"
tar -tzf "$dir/uploads.tar.gz" >/dev/null
(cd "$dir" && sha256sum rental_home.sql.gz uploads.tar.gz > SHA256SUMS)
echo "Đã sao lưu vào $dir"
