package com.cloudprojecteam.cloud_project_api.common;

import com.cloudprojecteam.cloud_project_api.common.ApiErrorResponse.InvalidField;
import java.time.Duration;
import java.util.List;

/**
 * API 명세에 정의된 에러를 반환해야 할 때 사용하는 예외입니다. 서비스 계층에서는 에러 코드만 전달하며, HTTP 상태
 * 코드와 응답 형식은 공통 예외 처리에서 결정합니다.
 *
 * <p>메시지를 별도로 지정하지 않으면 에러 코드의 기본 메시지를 사용합니다. 요청 횟수 제한처럼 재시도 시점을
 * 안내해야 하는 경우에는 대기 시간도 함께 전달합니다.
 *
 * <p>입력값 검증에 실패한 필드 목록을 함께 전달할 수 있습니다.
 *
 * <p>API 명세에서는 여러 필드의 검증 실패를 하나의 응답에 포함하도록 정의합니다. 따라서 서비스 계층에서 확인한
 * 검증 실패를 모아 한 번에 전달할 수 있도록 합니다.
 */
public class ApiException extends RuntimeException {

	private final ErrorCode errorCode;

	private final Duration retryAfter;

	private final List<InvalidField> invalidFields;

	public ApiException(ErrorCode errorCode) {
		this(errorCode, errorCode.defaultMessage(), null, null);
	}

	public ApiException(ErrorCode errorCode, String message) {
		this(errorCode, message, null, null);
	}

	public ApiException(ErrorCode errorCode, Duration retryAfter) {
		this(errorCode, errorCode.defaultMessage(), retryAfter, null);
	}

	public ApiException(ErrorCode errorCode, List<InvalidField> invalidFields) {
		this(errorCode, errorCode.defaultMessage(), null, invalidFields);
	}

	public ApiException(ErrorCode errorCode, String message, Duration retryAfter) {
		this(errorCode, message, retryAfter, null);
	}

	private ApiException(ErrorCode errorCode, String message, Duration retryAfter, List<InvalidField> invalidFields) {
		super(message);
		this.errorCode = errorCode;
		this.retryAfter = retryAfter;
		this.invalidFields = invalidFields;
	}

	public ErrorCode errorCode() {
		return this.errorCode;
	}

	public Duration retryAfter() {
		return this.retryAfter;
	}

	public List<InvalidField> invalidFields() {
		return this.invalidFields;
	}

}
