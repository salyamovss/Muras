#!/bin/sh
# Restores a backup made by backup.sh. Overwrites the current data.
# Usage: scripts/restore.sh /var/backups/muras/db_2026-12-01_0300.dump /var/backups/muras/files_2026-12-01_0300.tar.gz
set -eu

[ $# -eq 2 ] || { echo "usage: $0 <db_*.dump> <files_*.tar.gz>"; exit 1; }
DB_DUMP=$(realpath "$1")
FILES=$(realpath "$2")

cd "$(dirname "$0")/.."
. ./.env

docker compose stop backend minio

docker compose exec -T postgres pg_restore -U "${DB_USERNAME:-library_user}" -d "${DB_NAME:-muras_library}" \
    --clean --if-exists --no-owner < "$DB_DUMP"

docker run --rm \
    -v muras_minio_data:/data \
    -v "$FILES":/backup/files.tar.gz:ro \
    alpine sh -c 'find /data -mindepth 1 -delete && tar xzf /backup/files.tar.gz -C /data'

docker compose start minio backend
echo "restore done"
