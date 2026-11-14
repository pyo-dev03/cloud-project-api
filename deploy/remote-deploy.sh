#!/bin/bash
# 운영 서버에서 실행하는 배포 스크립트입니다. 배포 워크플로가 스크립트를 서버에 전달하고,
# 애플리케이션 이미지 태그와 백업 이미지 태그를 인자로 넘겨 실행합니다.
set -euo pipefail

APP_DIR=/srv/app
# 프론트엔드 빌드 산출물을 저장하는 디렉터리입니다. 릴리스 과정에서 하위에 버전별
# 디렉터리를 생성하고, `current` 심볼릭 링크로 현재 배포된 버전을 가리키도록 관리합니다.
FRONTEND_DIR=/srv/app/frontend
AWS_REGION=ap-northeast-2
PARAMETER_PREFIX=/cloud-project
HEALTH_RETRIES=30
HEALTH_INTERVAL=2
# 서버에 보관할 애플리케이션 이미지의 저장소와 태그 보관 개수를 정의합니다. 저장소
# 이름은 배포 워크플로에서 게시하는 이미지 이름 및 컴포즈 파일의 `app` 서비스 이미지
# 이름과 일치해야 합니다.
#
# 현재 배포 중인 태그를 포함해 최근 5개를 보관합니다. 프론트엔드 릴리스도 최근 5개
# 버전을 보관하므로 롤백 가능한 버전 수를 동일하게 유지합니다.
#
# 이미지 간 기반 레이어를 공유하므로 5개를 보관해도 약 0.73GB의 디스크 공간만
# 사용합니다. 2026년 11월 15일 운영 서버에서 측정한 결과, 공유 레이어는 312MB였으며
# 이미지별 고유 용량은 최대 83MB였습니다.
#
# 서버에서 삭제한 태그도 GHCR에는 남아 있으므로 해당 태그로 롤백할 때는 이미지를 다시
# 다운로드해 배포합니다.
APP_IMAGE_REPOSITORY=ghcr.io/26-2-cloud-project-c-team/cloud-project-api
KEEP_APP_IMAGE_TAGS=5

IMAGE_TAG="${1:?}"
BACKUP_IMAGE_TAG="${2:?}"

# 설정값과 민감 정보를 모두 SSM Parameter Store에서 조회합니다. 인스턴스 프로파일에
# 읽기 권한이 부여되어 있어 별도의 AWS 자격 증명은 필요하지 않습니다.
read_parameter() {
	aws ssm get-parameter \
		--region "$AWS_REGION" \
		--name "${PARAMETER_PREFIX}/$1" \
		--with-decryption \
		--query 'Parameter.Value' \
		--output text
}

# 등록되지 않아도 배포를 계속할 수 있는 선택 파라미터를 조회합니다.
#
# 허용 도메인처럼 필수가 아닌 설정값에 사용하며, 조회에 실패하면 빈 문자열을 반환합니다. 필수 설정값은 기존
# 조회 함수를 사용하여 값이 없을 경우 배포가 실패하도록 유지합니다.
read_optional_parameter() {
	aws ssm get-parameter \
		--region "$AWS_REGION" \
		--name "${PARAMETER_PREFIX}/$1" \
		--with-decryption \
		--query 'Parameter.Value' \
		--output text 2>/dev/null || true
}

# 지정한 저장소의 이미지 태그를 빌드 시각순으로 정렬해 최근 지정된 개수만 남기고
# 나머지를 삭제합니다.
#
# Docker는 이미지 다운로드 시각을 기록하지 않으므로 빌드 시각을 기준으로 정렬합니다.
# 이전 태그로 롤백하면 현재 배포 중인 태그가 오래된 태그로 분류될 수 있어 정렬 결과와
# 관계없이 삭제 대상에서 제외합니다. 현재 태그도 보관 개수에 포함됩니다.
#
# 현재 태그 외에 다른 태그가 없으면 필터 결과가 비어 오류 상태가 반환되지만, 정상적인
# 상황이므로 오류로 처리하지 않습니다. 여러 태그가 동일한 이미지를 가리키는 경우에는
# 해당 태그만 제거하고 이미지는 유지합니다.
remove_old_image_tags() {
	local repository="$1" current_tag="$2" keep="$3"
	docker image ls --filter "reference=${repository}" --format '{{.CreatedAt}}\t{{.Tag}}' \
		| sort -r | cut -f2 | { grep -vxF "$current_tag" || true; } \
		| tail -n "+${keep}" | sed "s|^|${repository}:|" | xargs -r docker image rm
}

DB_PASSWORD="$(read_parameter db-password)"
GHCR_TOKEN="$(read_parameter ghcr-token)"
GHCR_USER="$(read_parameter ghcr-username)"
PHOTO_BUCKET="$(read_parameter images-bucket)"
PHOTO_CDN_DOMAIN="$(read_parameter cdn-domain)"
BACKUPS_BUCKET="$(read_parameter backups-bucket)"
ACME_EMAIL="$(read_parameter acme-email)"
SITE_ADDRESS="$(read_parameter site-address)"
API_DOCS_PASSWORD_HASH="$(read_parameter api-docs-password-hash)"
ADMIN_GOOGLE_CLIENT_ID="$(read_parameter admin-google-client-id)"
ADMIN_ALLOWED_ADMINS="$(read_parameter admin-allowed-admins)"
SESSION_ADMIN_SIGNING_KEY="$(read_parameter session-admin-signing-key)"
ADMIN_ALLOWED_DOMAIN="$(read_optional_parameter admin-allowed-domain)"
KAKAO_REST_API_KEY="$(read_optional_parameter kakao-rest-api-key)"
echo '파라미터 조회를 완료했습니다.'

cd "$APP_DIR"

# 프론트엔드 빌드 산출물을 저장할 디렉터리를 미리 생성합니다. Caddy가 해당 디렉터리를
# 읽기 전용으로 마운트하므로, 디렉터리가 없을 경우 마운트 대상이 의도와 다르게 생성될
# 수 있습니다.
#
# 첫 프론트엔드 배포 전에는 `current` 심볼릭 링크가 없어 정적 파일 요청에 HTTP 404를
# 반환합니다. 이 상태에서도 애플리케이션 배포는 정상적으로 완료됩니다.
mkdir -p "${FRONTEND_DIR}/releases"

# 환경 파일에 DB 비밀번호가 포함되므로 파일 소유자에게만 읽기 및 쓰기 권한을 부여합니다.
# PostgreSQL 컨테이너의 초기화 비밀번호는 최초 기동 시에만 적용되므로, 파라미터를
# 변경할 때는 DB 사용자 비밀번호도 함께 변경해야 합니다.
#
# 비밀번호 해시에 포함된 `$` 문자가 환경 변수로 확장되지 않도록 작은따옴표로 감싸 환경 파일에
# 기록합니다. 따옴표 없이 기록하면 해시의 일부가 빈 문자열로 치환될 수 있습니다.
umask 077
cat >.env <<ENV
IMAGE_TAG=${IMAGE_TAG}
BACKUP_IMAGE_TAG=${BACKUP_IMAGE_TAG}
POSTGRES_DB=cloudproject
POSTGRES_USER=cloudproject
POSTGRES_PASSWORD=${DB_PASSWORD}
POSTGRES_DATA_DIR=/srv/postgres
SITE_ADDRESS=${SITE_ADDRESS}
FRONTEND_DIR=${FRONTEND_DIR}
ACME_EMAIL=${ACME_EMAIL}
API_DOCS_PASSWORD_HASH='${API_DOCS_PASSWORD_HASH}'
PHOTO_BUCKET=${PHOTO_BUCKET}
PHOTO_CDN_DOMAIN=${PHOTO_CDN_DOMAIN}
BACKUPS_BUCKET=${BACKUPS_BUCKET}
AWS_REGION=${AWS_REGION}
ADMIN_GOOGLE_CLIENT_ID='${ADMIN_GOOGLE_CLIENT_ID}'
ADMIN_ALLOWED_ADMINS='${ADMIN_ALLOWED_ADMINS}'
ADMIN_ALLOWED_DOMAIN='${ADMIN_ALLOWED_DOMAIN}'
SESSION_ADMIN_SIGNING_KEY='${SESSION_ADMIN_SIGNING_KEY}'
KAKAO_REST_API_KEY='${KAKAO_REST_API_KEY}'
ENV
umask 022
echo '환경 파일 생성을 완료했습니다.'

printf '%s' "$GHCR_TOKEN" | docker login ghcr.io --username "$GHCR_USER" --password-stdin

echo '컨테이너 이미지를 가져옵니다.'
docker compose pull
docker compose up -d

# Docker Compose는 마운트된 설정 파일의 내용 변경만으로 컨테이너를 재생성하지 않습니다.
# 서비스 중단 없이 변경된 설정을 다시 로드하고, 설정에 오류가 있으면 배포를 실패 처리합니다.
docker compose exec -T caddy caddy reload --config /etc/caddy/Caddyfile --adapter caddyfile
echo '설정 재적용을 완료했습니다.'
echo '컨테이너 교체를 완료했습니다. 기동 상태를 확인합니다.'

# 애플리케이션 이미지에는 HTTP 요청 도구가 포함되어 있지 않으므로 Caddy 컨테이너에서
# 기동 상태를 확인합니다.
healthy=no
for _ in $(seq 1 "$HEALTH_RETRIES"); do
	if docker compose exec -T caddy wget -qO- http://app:8080/actuator/health 2>/dev/null | grep -q '"status":"UP"'; then
		healthy=yes
		break
	fi
	sleep "$HEALTH_INTERVAL"
done

if [ "$healthy" != yes ]; then
	echo '기동 확인에 실패했습니다. 아래에서 컨테이너 상태와 애플리케이션 로그를 확인할 수 있습니다.' >&2
	docker compose ps >&2
	docker compose logs --tail 50 app >&2
	exit 1
fi
echo '기동 확인을 완료했습니다.'

install -m 644 systemd/cloud-project-backup.service /etc/systemd/system/cloud-project-backup.service
install -m 644 systemd/cloud-project-backup.timer /etc/systemd/system/cloud-project-backup.timer
systemctl daemon-reload
systemctl enable --now cloud-project-backup.timer
echo '백업 타이머 설치를 완료했습니다.'

# 이전 애플리케이션 이미지와 태그가 없는 이미지를 정리합니다. 애플리케이션 기동 확인이
# 끝난 뒤 실행하며, 이미지 정리에 실패하더라도 배포는 성공으로 처리하고 경고만
# 출력합니다.
#
# 백업 이미지는 백업 실행 시에만 컨테이너가 생성되므로 평소에는 참조하는 컨테이너가
# 없습니다. 사용하지 않는 이미지를 일괄 삭제하면 백업 이미지까지 삭제될 수 있으므로
# 저장소를 지정해 애플리케이션 이미지만 정리합니다.
if remove_old_image_tags "$APP_IMAGE_REPOSITORY" "$IMAGE_TAG" "$KEEP_APP_IMAGE_TAGS"; then
	echo '이전 애플리케이션 이미지 정리를 완료했습니다.'
else
	echo '이전 애플리케이션 이미지 정리에 실패했습니다. 배포 결과에는 영향을 주지 않습니다.' >&2
fi
docker image prune -f \
	|| echo '태그가 없는 이미지 정리에 실패했습니다. 배포 결과에는 영향을 주지 않습니다.' >&2
