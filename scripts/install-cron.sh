#!/usr/bin/env bash
# Run once on the VPS as the user who runs Docker Compose.
set -euo pipefail
cd "$(dirname "$0")/.."
command -v crontab >/dev/null
directory=$(pwd -P)
if [[ ! $directory =~ ^/[a-zA-Z0-9_./-]+$ ]]; then
    echo "Chọn thư mục dự án không có dấu cách, ví dụ /opt/nhatro." >&2
    exit 1
fi
umask 077
current=$(mktemp)
trap 'rm -f "$current" "$current.err"' EXIT
if ! LC_ALL=C crontab -l > "$current" 2>"$current.err"; then
    grep -qi 'no crontab for' "$current.err" || { cat "$current.err" >&2; exit 1; }
fi
mkdir -p backups
{
    sed '/^# BEGIN nhatro maintenance$/,/^# END nhatro maintenance$/d' "$current"
    echo '# BEGIN nhatro maintenance'
    echo "17 2 * * * cd $directory && ./scripts/backup.sh >> backups/maintenance.log 2>&1"
    echo '# END nhatro maintenance'
} | crontab -
