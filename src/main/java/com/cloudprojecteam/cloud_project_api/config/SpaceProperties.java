package com.cloudprojecteam.cloud_project_api.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 공간 목록에서 오래된 공간을 판정하는 기준 일수를 관리합니다.
 *
 * <p>운영 중 기준을 조정할 수 있도록 설정값으로 분리합니다.
 */
@ConfigurationProperties(prefix = "space")
public record SpaceProperties(int staleAfterDays) {
}
