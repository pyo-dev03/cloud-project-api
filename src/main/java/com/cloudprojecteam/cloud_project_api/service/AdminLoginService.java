package com.cloudprojecteam.cloud_project_api.service;

import com.cloudprojecteam.cloud_project_api.common.ApiException;
import com.cloudprojecteam.cloud_project_api.common.ErrorCode;
import com.cloudprojecteam.cloud_project_api.common.RequestRateLimiter;
import com.cloudprojecteam.cloud_project_api.config.AdminProperties;
import com.cloudprojecteam.cloud_project_api.domain.Admin;
import com.cloudprojecteam.cloud_project_api.infrastructure.AdminIdTokenVerifier;
import com.cloudprojecteam.cloud_project_api.infrastructure.VerifiedGoogleAccount;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 관리자 로그인 요청을 처리합니다. 요청 횟수 제한을 확인한 후 Google ID 토큰을 검증하고, 허용 도메인과 관리자 허용
 * 목록을 확인하여 관리자 정보를 반환합니다.
 *
 * <p>토큰 검증에는 외부 호출이 포함되므로 요청 횟수 제한을 먼저 적용합니다. 제한을 통과한 요청에 대해서만 토큰
 * 검증을 수행합니다.
 *
 * <p>허용 도메인은 설정값이 존재할 때만 검증하며, 설정되지 않은 경우 도메인 제한을 적용하지 않습니다. 허용 도메인이나
 * 허용 목록 검증에 실패하면 권한 없음으로 처리하고 세션을 발급하지 않습니다.
 */
@Service
public class AdminLoginService {

	private static final String RATE_LIMIT_KEY_PREFIX = "admin-login:";

	private final AdminIdTokenVerifier idTokenVerifier;

	private final AdminDirectory adminDirectory;

	private final RequestRateLimiter rateLimiter;

	private final AdminProperties adminProperties;

	AdminLoginService(AdminIdTokenVerifier idTokenVerifier, AdminDirectory adminDirectory,
			RequestRateLimiter rateLimiter, AdminProperties adminProperties) {
		this.idTokenVerifier = idTokenVerifier;
		this.adminDirectory = adminDirectory;
		this.rateLimiter = rateLimiter;
		this.adminProperties = adminProperties;
	}

	public Admin login(String idToken, String clientIp) {
		AdminProperties.LoginRateLimit rateLimit = this.adminProperties.loginRateLimit();
		this.rateLimiter.acquire(RATE_LIMIT_KEY_PREFIX + clientIp, rateLimit.maxAttempts(), rateLimit.window())
				.ifPresent(retryAfter -> {
					throw new ApiException(ErrorCode.COMMON_RATE_LIMITED, retryAfter);
				});
		VerifiedGoogleAccount account = this.idTokenVerifier.verify(idToken);
		if (!isAllowedDomain(account.hostedDomain())) {
			throw new ApiException(ErrorCode.ADMIN_NOT_ALLOWED);
		}
		return this.adminDirectory.findByEmail(account.email())
				.orElseThrow(() -> new ApiException(ErrorCode.ADMIN_NOT_ALLOWED));
	}

	private boolean isAllowedDomain(String hostedDomain) {
		String allowedDomain = this.adminProperties.allowedDomain();
		if (!StringUtils.hasText(allowedDomain)) {
			return true;
		}
		return allowedDomain.equalsIgnoreCase(hostedDomain);
	}

}
