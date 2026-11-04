package com.cloudprojecteam.cloud_project_api.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 세션 쿠키의 만료 기간을 관리하는 설정값입니다. 사용자 세션은 요청할 때마다 만료 기간을 연장하며, 관리자 세션에는
 * API 명세에서 확정한 30일을 적용합니다.
 *
 * <p>운영 중 만료 기간을 조정할 수 있도록 설정값으로 분리합니다.
 */
@ConfigurationProperties(prefix = "session")
public record SessionProperties(Duration userMaxAge, Duration adminMaxAge) {
}
