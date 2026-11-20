package com.cloudprojecteam.cloud_project_api.service;

import com.cloudprojecteam.cloud_project_api.common.ApiException;
import com.cloudprojecteam.cloud_project_api.common.ErrorCode;
import com.cloudprojecteam.cloud_project_api.common.RequestRateLimiter;
import java.time.Duration;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * 인증 없이 호출하는 쓰기 요청의 횟수를 제한합니다. 후기 저장과 재조사 요청 저장이 같은 허용 횟수를 공유합니다.
 *
 * <p>세션 쿠키는 클라이언트가 지우고 다시 발급받을 수 있으므로 세션 기준 제한과 함께 요청 출처 IP 주소 기준 제한을
 * 적용합니다. 제한값은 API 명세에서 고정값으로 정의했으므로 코드 상수로 관리합니다.
 *
 * <p>요청 횟수는 저장 결과와 관계없이 기록해야 하므로 컨트롤러에서 서비스 트랜잭션을 시작하기 전에 확인합니다.
 */
@Component
public class AnonymousWriteLimiter {

	private static final Duration WINDOW = Duration.ofMinutes(1);

	private static final int MAX_PER_SESSION = 10;

	private static final int MAX_PER_IP = 60;

	private final RequestRateLimiter rateLimiter;

	AnonymousWriteLimiter(RequestRateLimiter rateLimiter) {
		this.rateLimiter = rateLimiter;
	}

	public void acquire(UUID deviceId, String clientIp) {
		this.rateLimiter.acquire("anonymous-write:session:" + deviceId, MAX_PER_SESSION, WINDOW)
				.or(() -> this.rateLimiter.acquire("anonymous-write:ip:" + clientIp, MAX_PER_IP, WINDOW))
				.ifPresent(retryAfter -> {
					throw new ApiException(ErrorCode.COMMON_RATE_LIMITED, retryAfter);
				});
	}

}
