package com.cloudprojecteam.cloud_project_api.common;

import org.springframework.http.HttpStatus;

/**
 * 전체 API에서 공통으로 사용하는 에러 코드입니다. API 명세의 에러 코드 표를 기준으로 정의하며, 각 코드에 HTTP
 * 상태 코드와 기본 메시지, 재시도 안내 헤더 필요 여부를 함께 관리합니다.
 *
 * <p>HTTP 상태 코드를 예외 처리 지점이 아닌 에러 코드에 정의한 이유는 명세에서 에러 코드별 상태 코드를 지정하기
 * 때문입니다. 두 값을 함께 관리하면 명세와 구현의 대응 관계가 명확해지고, 새 에러 코드를 추가할 때 수정 범위를 한
 * 곳으로 제한할 수 있습니다.
 *
 * <p>기본 메시지는 명세에 정의된 문구를 사용합니다. 특정 API에서 더 구체적인 메시지가 필요하면 예외를 발생시키는
 * 쪽에서 직접 지정합니다.
 *
 * <p>클라이언트는 HTTP 상태 코드가 아닌 에러 코드를 기준으로 오류를 처리하므로, 새 에러 코드는 API 명세에 먼저
 * 등록한 뒤 이 enum에 추가합니다.
 */
public enum ErrorCode {

	COMMON_VALIDATION_FAILED(HttpStatus.BAD_REQUEST, "요청 값이 유효하지 않습니다.", false),
	COMMON_BAD_REQUEST(HttpStatus.BAD_REQUEST, "요청 형식이 올바르지 않습니다.", false),
	COMMON_INVALID_API_VERSION(HttpStatus.BAD_REQUEST, "지원하지 않는 API 버전입니다.", false),
	COMMON_PAYLOAD_TOO_LARGE(HttpStatus.CONTENT_TOO_LARGE, "요청이 너무 큽니다.", false),
	COMMON_UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "지원하지 않는 미디어 타입입니다.", false),
	COMMON_RATE_LIMITED(HttpStatus.TOO_MANY_REQUESTS, "요청이 너무 많습니다. 잠시 후 다시 시도해 주세요.", true),
	COMMON_INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 내부 오류가 발생했습니다.", false),
	COMMON_SERVICE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "일시적으로 서비스를 이용할 수 없습니다.", true),
	AUTH_INVALID_GOOGLE_TOKEN(HttpStatus.UNAUTHORIZED, "Google 로그인 토큰을 확인할 수 없습니다.", false),
	ADMIN_NOT_ALLOWED(HttpStatus.FORBIDDEN, "관리자 명단에 없는 계정입니다.", false),
	AUTH_SESSION_INVALID(HttpStatus.UNAUTHORIZED, "관리자 로그인이 필요합니다.", false),
	SPACE_NOT_FOUND(HttpStatus.NOT_FOUND, "공간을 찾을 수 없습니다.", false),
	BUILDING_NOT_FOUND(HttpStatus.NOT_FOUND, "건물을 찾을 수 없습니다.", false),
	REINSPECTION_NOTHING_PENDING(HttpStatus.CONFLICT, "처리할 재조사 요청이 없습니다.", false);

	private final HttpStatus status;

	private final String defaultMessage;

	private final boolean retryAfterRequired;

	ErrorCode(HttpStatus status, String defaultMessage, boolean retryAfterRequired) {
		this.status = status;
		this.defaultMessage = defaultMessage;
		this.retryAfterRequired = retryAfterRequired;
	}

	public HttpStatus status() {
		return this.status;
	}

	public String defaultMessage() {
		return this.defaultMessage;
	}

	public boolean retryAfterRequired() {
		return this.retryAfterRequired;
	}

}
