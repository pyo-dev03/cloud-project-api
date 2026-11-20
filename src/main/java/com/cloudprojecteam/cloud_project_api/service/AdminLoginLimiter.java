package com.cloudprojecteam.cloud_project_api.service;

import com.cloudprojecteam.cloud_project_api.common.ApiException;
import com.cloudprojecteam.cloud_project_api.common.ErrorCode;
import com.cloudprojecteam.cloud_project_api.common.RequestRateLimiter;
import com.cloudprojecteam.cloud_project_api.config.AdminProperties;
import org.springframework.stereotype.Component;

/**
 * 관리자 로그인 요청 횟수를 클라이언트 IP 주소 기준으로 제한합니다.
 *
 * <p>허용 횟수와 시간 창은 API 명세에서 운영 설정값으로 정의했으므로 설정을 통해 관리합니다.
 */
@Component
public class AdminLoginLimiter {

	private static final String KEY_PREFIX = "admin-login:";

	private final RequestRateLimiter rateLimiter;

	private final AdminProperties adminProperties;

	AdminLoginLimiter(RequestRateLimiter rateLimiter, AdminProperties adminProperties) {
		this.rateLimiter = rateLimiter;
		this.adminProperties = adminProperties;
	}

	public void acquire(String clientIp) {
		AdminProperties.LoginRateLimit rateLimit = this.adminProperties.loginRateLimit();
		this.rateLimiter.acquire(KEY_PREFIX + clientIp, rateLimit.maxAttempts(), rateLimit.window())
				.ifPresent(retryAfter -> {
					throw new ApiException(ErrorCode.COMMON_RATE_LIMITED, retryAfter);
				});
	}

}
