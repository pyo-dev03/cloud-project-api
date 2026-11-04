package com.cloudprojecteam.cloud_project_api.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

/**
 * API 명세에 정의된 공통 에러 응답 모델입니다. 모든 에러는 에러 코드와 메시지를 포함한 단일 객체로 반환합니다.
 * 입력값 검증에 실패한 경우에만 실패한 필드 목록을 추가로 반환합니다.
 */
public record ApiErrorResponse(ApiError error) {

	public record ApiError(ErrorCode code, String message,
			// 검증 실패 상세 정보가 없으면 해당 필드를 응답에서 생략합니다.
			//
			// 값이 없는 필드를 `null`로 반환하는 공통 규칙의 예외입니다. API 명세에서 검증 실패 응답에만 이
			// 필드를 포함하도록 정의했기 때문입니다.
			@JsonInclude(JsonInclude.Include.NON_NULL) ValidationDetails details) {
	}

	public record ValidationDetails(List<InvalidField> fields) {
	}

	public record InvalidField(String field, String reason) {
	}

	public static ApiErrorResponse of(ErrorCode code, String message) {
		return new ApiErrorResponse(new ApiError(code, message, null));
	}

	public static ApiErrorResponse of(ErrorCode code, String message, List<InvalidField> fields) {
		return new ApiErrorResponse(new ApiError(code, message, new ValidationDetails(fields)));
	}

}
