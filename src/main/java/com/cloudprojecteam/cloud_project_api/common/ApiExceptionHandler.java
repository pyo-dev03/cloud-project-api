package com.cloudprojecteam.cloud_project_api.common;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.accept.InvalidApiVersionException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 프레임워크에서 발생한 예외를 API 명세에 정의된 공통 에러 응답 형식으로 변환합니다. 프레임워크의 기본 에러 응답을
 * 그대로 반환하면 명세와 형식이 달라져 클라이언트가 에러 코드를 기준으로 처리할 수 없습니다.
 *
 * <p>응답 메시지는 OpenAPI 문서에 정의된 문구를 그대로 사용합니다. 다른 예외에 대한 변환 로직은 공통 에러 응답
 * 작업에서 이 클래스에 추가합니다.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

	@ExceptionHandler(InvalidApiVersionException.class)
	ResponseEntity<ApiErrorResponse> handleInvalidApiVersion(InvalidApiVersionException exception) {
		return ResponseEntity.status(HttpStatus.BAD_REQUEST)
				.body(ApiErrorResponse.of(ErrorCode.COMMON_INVALID_API_VERSION, "지원하지 않는 API 버전입니다."));
	}

}
