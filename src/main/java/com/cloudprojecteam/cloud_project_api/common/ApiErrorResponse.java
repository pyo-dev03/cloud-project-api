package com.cloudprojecteam.cloud_project_api.common;

/**
 * API 명세에 정의된 공통 에러 응답 모델입니다. 모든 에러는 에러 코드와 메시지를 포함한 단일 객체로 반환합니다.
 *
 * <p>입력값 검증 실패 시 제공하는 상세 정보는 공통 에러 응답 작업에서 추가합니다.
 */
public record ApiErrorResponse(ApiError error) {

	public record ApiError(ErrorCode code, String message) {
	}

	public static ApiErrorResponse of(ErrorCode code, String message) {
		return new ApiErrorResponse(new ApiError(code, message));
	}

}
