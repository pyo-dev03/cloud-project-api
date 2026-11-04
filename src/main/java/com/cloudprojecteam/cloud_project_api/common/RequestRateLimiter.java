package com.cloudprojecteam.cloud_project_api.common;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.stereotype.Component;

/**
 * 동일한 키로 들어오는 요청 횟수를 지정된 시간 창 내에서 제한합니다.
 *
 * <p>허용 횟수를 초과하면 남은 대기 시간을 반환하고, 초과하지 않으면 빈 값을 반환합니다. 제한 결과를 HTTP 응답으로
 * 변환하는 책임은 호출부에 둡니다.
 *
 * <p>요청 기록은 애플리케이션 메모리에 저장합니다. 현재 단일 인스턴스 구성에서는 이 방식으로 제한할 수 있지만,
 * 인스턴스가 늘어나면 전체 허용 횟수도 인스턴스 수에 비례해 증가합니다. 다중 인스턴스 환경으로 전환할 때는 공유
 * 저장소 기반 구현으로 교체해야 합니다.
 */
@Component
public class RequestRateLimiter {

	private static final int PRUNE_THRESHOLD = 1024;

	private final Map<String, Window> windows = new ConcurrentHashMap<>();

	public Optional<Duration> acquire(String key, int maxAttempts, Duration window) {
		Instant now = Instant.now();
		pruneIfNeeded(now);
		Window current = this.windows.compute(key,
				(ignored, existing) -> existing == null || !existing.contains(now) ? new Window(now.plus(window))
						: existing);
		if (current.attempts().incrementAndGet() > maxAttempts) {
			return Optional.of(Duration.between(now, current.expiresAt()));
		}
		return Optional.empty();
	}

	private void pruneIfNeeded(Instant now) {
		if (this.windows.size() < PRUNE_THRESHOLD) {
			return;
		}
		this.windows.values().removeIf(window -> !window.contains(now));
	}

	private record Window(Instant expiresAt, AtomicInteger attempts) {

		private Window(Instant expiresAt) {
			this(expiresAt, new AtomicInteger());
		}

		private boolean contains(Instant now) {
			return now.isBefore(this.expiresAt);
		}

	}

}
