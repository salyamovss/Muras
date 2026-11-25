#!/bin/sh
# Daily backup of the database and uploaded files.
# cron: 0 3 * * * /opt/muras/Muras/deploy/scripts/backup.sh >> /var/log/muras-backup.log 2>&1
set -eu

cd "$(dirname "$0")/.."
. ./.env

BACKUP_DIR=${BACKUP_DIR:-/var/backups/muras}
KEEP_DAYS=${BACKUP_KEEP_DAYS:-14}
STAMP=$(date +%Y-%m-%d_%H%M)
mkdir -p "$BACKUP_DIR"

docker compose exec -T postgres pg_dump -U "${DB_USERNAME:-library_user}" -d "${DB_NAME:-muras_library}" -Fc \
    > "$BACKUP_DIR/db_$STAMP.dump"

docker run --rm \
    -v muras_minio_data:/data:ro \
    -v "$BACKUP_DIR":/backup \
    alpine tar czf "/backup/files_$STAMP.tar.gz" -C /data .

find "$BACKUP_DIR" -name 'db_*.dump' -mtime +"$KEEP_DAYS" -delete
find "$BACKUP_DIR" -name 'files_*.tar.gz' -mtime +"$KEEP_DAYS" -delete

echo "$(date '+%F %T') backup done: db_$STAMP.dump files_$STAMP.tar.gz"
