package com.cloudprojecteam.cloud_project_api.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 관리자 인증에 필요한 설정값을 관리합니다. Google 클라이언트 ID, 허용 도메인, 관리자 허용 목록, 로그인 요청
 * 제한값으로 구성됩니다.
 *
 * <p>관리자 허용 목록에는 팀원의 실제 이름이 포함되므로 저장소에 기본값을 두지 않고 설정값으로 주입합니다. 운영
 * 환경에서는 파라미터 저장소에서 조회한 값을 환경 변수로 전달합니다.
 *
 * <p>허용 도메인은 선택 설정이며, 값이 없으면 도메인 제한을 적용하지 않습니다.
 */
@ConfigurationProperties(prefix = "admin")
public record AdminProperties(String googleClientId, String allowedDomain, List<String> allowedAdmins,
		LoginRateLimit loginRateLimit) {

	public record LoginRateLimit(int maxAttempts, Duration window) {
	}

}
