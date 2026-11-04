package com.cloudprojecteam.cloud_project_api.common;

/**
 * 전체 API에서 공통으로 사용하는 에러 코드입니다. 클라이언트는 HTTP 상태 코드가 아닌 에러 코드를 기준으로 오류를
 * 구분하고 처리합니다.
 *
 * <p>이번 작업에서는 지원하지 않는 API 버전에 대한 에러 코드만 정의합니다. 나머지 코드는 공통 에러 응답 작업에서
 * 추가합니다.
 */
public enum ErrorCode {

	COMMON_INVALID_API_VERSION

}
