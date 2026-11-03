package com.cloudprojecteam.cloud_project_api.config;

import org.springdoc.core.configuration.SpringDocConfiguration;
import org.springdoc.core.properties.SpringDocConfigProperties;
import org.springdoc.core.providers.ObjectMapperProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * OpenAPI 문서를 Swagger UI에서 조회할 수 있도록 구성합니다. 코드 기반 문서 자동 생성을 비활성화하고,
 * 이 과정에서 함께 비활성화되는 필수 빈 3개를 등록합니다.
 *
 * <p>{@code springdoc.swagger-ui.enabled} 속성으로 Swagger UI와 OpenAPI 문서의 공개 여부를 함께
 * 제어합니다. 속성이 정의되지 않으면 둘 다 등록하지 않습니다. springdoc 버전 업그레이드 시에는 해당
 * 속성명이 유지되는지 확인해야 합니다. 속성명이 변경되면 문서는 비공개 상태로 유지되지만 Swagger UI만
 * 활성화될 수 있습니다.
 *
 * <p>OpenAPI 문서와 Swagger UI의 모든 경로를 {@code /api-docs} 접두사 아래에 배치합니다. 웹 서버에서 해당
 * 경로의 접근 권한을 일괄 관리하기 위한 구성입니다. 접두사를 변경하면 웹 서버의 접근 제한 설정도 함께 수정해야
 * 합니다.
 */
@Configuration
@ConditionalOnProperty(name = "springdoc.swagger-ui.enabled", havingValue = "true", matchIfMissing = false)
public class ApiDocsConfig implements WebMvcConfigurer {

	@Bean
	SpringDocConfiguration springDocConfiguration() {
		return new SpringDocConfiguration();
	}

	@Bean
	SpringDocConfigProperties springDocConfigProperties() {
		return new SpringDocConfigProperties();
	}

	@Bean
	ObjectMapperProvider objectMapperProvider(SpringDocConfigProperties springDocConfigProperties) {
		return new ObjectMapperProvider(springDocConfigProperties);
	}

	@Override
	public void addResourceHandlers(ResourceHandlerRegistry registry) {
		// OpenAPI 문서를 기본 정적 리소스 경로와 분리하여 관리하므로, 별도의 리소스 핸들러를 통해
		// 공개합니다. 기본 정적 리소스 경로에 배치하면 해당 설정이 비활성화되어도 문서에 접근할 수 있습니다.
		//
		// 요청 경로에서 상대 경로를 정상적으로 추출할 수 있도록 URL 패턴에 와일드카드를 사용합니다.
		// 와일드카드가 없으면 상대 경로가 빈 문자열로 계산되어 문서 파일을 찾지 못합니다.
		//
		// 리소스 핸들러에도 springdoc 설정과 동일한 `/api-docs` 접두사를 적용합니다.
		registry.addResourceHandler("/api-docs/*.yaml")
				.addResourceLocations("classpath:/openapi/");
	}

}
