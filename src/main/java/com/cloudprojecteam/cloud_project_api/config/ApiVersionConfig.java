package com.cloudprojecteam.cloud_project_api.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ApiVersionConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * API 버전을 {@code API-Version} 요청 헤더로 지정하도록 설정합니다. 헤더를 생략하면 서버의 기본 버전인 1을
 * 적용합니다.
 *
 * <p>지원 버전은 이 클래스에 명시적으로 등록하며, 컨트롤러 매핑에서 버전을 자동으로 수집하지 않습니다. 지원 버전
 * 목록을 한 곳에서 관리해 버전 변경 시 확인할 범위를 명확히 하고, 컨트롤러 매핑에 새 버전을 지정한 뒤 지원 목록
 * 갱신을 누락하는 문제를 방지합니다.
 *
 * <p>새 API 버전을 도입할 때는 지원 버전 목록에 추가하고, 응답 구조가 실제로 달라지는 오퍼레이션에만 매핑 버전을
 * 지정합니다. 버전 조건이 없는 매핑은 지원하는 모든 버전에 적용되므로, 버전별 동작이 동일한 오퍼레이션은 수정할
 * 필요가 없습니다.
 *
 * <p>지원하지 않는 버전이 전달되면 프레임워크에서 예외가 발생합니다. 해당 예외를 API 명세에 정의된 공통 에러 응답
 * 형식으로 변환하는 작업은 공통 예외 처리에서 담당합니다.
 */
@Configuration
public class ApiVersionConfig implements WebMvcConfigurer {

	public static final String API_VERSION_HEADER = "API-Version";

	public static final String DEFAULT_API_VERSION = "1";

	@Override
	public void configureApiVersioning(ApiVersionConfigurer configurer) {
		// 기본 버전도 지원 버전 목록에 등록합니다. 프레임워크는 `API-Version` 헤더가 없는 요청에도 기본 버전을
		// 적용해 검증하므로, 기본 버전이 목록에 없으면 헤더를 생략한 요청도 검증에 실패해 HTTP 400을 반환합니다.
		configurer.useRequestHeader(API_VERSION_HEADER)
				.setDefaultVersion(DEFAULT_API_VERSION)
				.addSupportedVersions(DEFAULT_API_VERSION)
				.detectSupportedVersions(false);
	}

}
