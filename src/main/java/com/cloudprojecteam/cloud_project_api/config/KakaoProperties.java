package com.cloudprojecteam.cloud_project_api.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 카카오 도보 경로 조회에 사용하는 REST API 키를 관리합니다.
 *
 * <p>키는 저장소에 두지 않고 외부 설정으로 주입합니다. 키가 없어도 애플리케이션은 기동하며, 이 경우 도보 경로
 * 조회는 항상 직선 경로를 반환합니다. 도보 경로는 외부 서비스 실패 시에도 대체 경로로 응답하도록 정의되어
 * 있으므로, 키 발급 전에도 다른 기능을 배포할 수 있도록 하기 위한 구성입니다.
 */
@ConfigurationProperties(prefix = "kakao")
public record KakaoProperties(String restApiKey) {
}
