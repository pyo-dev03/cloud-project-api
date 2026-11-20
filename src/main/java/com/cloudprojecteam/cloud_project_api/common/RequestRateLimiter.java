package com.cloudprojecteam.cloud_project_api.common;

import com.cloudprojecteam.cloud_project_api.domain.RateLimitWindow;
import com.cloudprojecteam.cloud_project_api.infrastructure.RateLimitWindowRepository;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 동일한 키로 들어오는 요청 횟수를 지정된 시간 창 내에서 제한합니다.
 *
 * <p>허용 횟수를 초과하면 남은 대기 시간을 반환하고, 초과하지 않으면 빈 값을 반환합니다. 제한 결과를 HTTP 응답으로
 * 변환하는 작업은 호출부에서 처리합니다.
 *
 * <p>요청 기록은 데이터베이스에 저장하므로 여러 인스턴스가 동일한 허용 횟수를 공유합니다.
 */
@Component
public class RequestRateLimiter {

	private final RateLimitWindowRepository windowRepository;

	public RequestRateLimiter(RateLimitWindowRepository windowRepository) {
		this.windowRepository = windowRepository;
	}

	/**
	 * 요청 횟수를 기록하고 허용 횟수 초과 여부를 판단합니다.
	 *
	 * <p>요청 횟수는 호출부의 처리 결과와 관계없이 별도 트랜잭션에서 커밋합니다. 서비스 트랜잭션 안에서 호출하면 기존
	 * 트랜잭션이 커넥션을 점유한 상태로 새 커넥션을 기다리게 되어, 동시 요청이 많을 때 커넥션 획득에 실패할 수
	 * 있습니다. 따라서 이 메서드는 서비스 트랜잭션 밖에서 호출해야 합니다.
	 */
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public Optional<Duration> acquire(String key, int maxAttempts, Duration window) {
		OffsetDateTime now = OffsetDateTime.now();
		this.windowRepository.recordAttempt(UuidV7.generate(), key, now, now.plus(window));
		RateLimitWindow current = this.windowRepository.findByLimitKey(key).orElseThrow();
		if (current.exceeds(maxAttempts)) {
			return Optional.of(current.retryAfter(now));
		}
		return Optional.empty();
	}

	/**
	 * 만료된 요청 횟수 기록을 삭제합니다.
	 *
	 * <p>모든 인스턴스에서 실행되며, 조건에 맞는 행을 단일 삭제 쿼리로 처리하므로 동시에 실행해도 결과가 같습니다. 정리
	 * 작업 중 새 시간 창이 시작된 행은 삭제 조건을 다시 확인할 때 제외됩니다.
	 */
	@Scheduled(fixedDelay = 1, timeUnit = TimeUnit.HOURS)
	@Transactional
	public void deleteExpiredWindows() {
		this.windowRepository.deleteExpired(OffsetDateTime.now());
	}

}
