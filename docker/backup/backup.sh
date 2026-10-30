#!/bin/sh
# DB 덤프를 생성해 S3에 업로드합니다. 오래된 백업 파일은 S3 버킷의 수명 주기 정책에 따라 자동으로 삭제됩니다.
set -eu

: "${POSTGRES_HOST:?}" "${POSTGRES_DB:?}" "${POSTGRES_USER:?}" "${PGPASSWORD:?}" "${BACKUPS_BUCKET:?}"

dump="/tmp/${POSTGRES_DB}-$(date -u +%Y%m%dT%H%M%SZ).dump"

pg_dump --host="$POSTGRES_HOST" --username="$POSTGRES_USER" --dbname="$POSTGRES_DB" \
	--format=custom --no-owner --no-privileges --file="$dump"

aws s3 cp "$dump" "s3://${BACKUPS_BUCKET}/postgres/$(basename "$dump")"
rm -f "$dump"
