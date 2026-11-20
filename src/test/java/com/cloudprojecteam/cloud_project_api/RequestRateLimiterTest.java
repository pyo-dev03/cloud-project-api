package com.cloudprojecteam.cloud_project_api;

import static org.assertj.core.api.Assertions.assertThat;

import com.cloudprojecteam.cloud_project_api.common.RequestRateLimiter;
import com.cloudprojecteam.cloud_project_api.infrastructure.RateLimitWindowRepository;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 여러 인스턴스 간 요청 횟수 기록 공유와 시간 창 만료 후 초기화를 검증합니다.
 *
 * <p>직접 생성한 두 번째 제한 객체는 동일한 데이터베이스를 사용하는 다른 인스턴스를 나타냅니다. 이 객체에는 Spring의
 * 트랜잭션 설정이 적용되지 않으므로 테스트에서 직접 트랜잭션을 시작합니다.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class RequestRateLimiterTest {

	@Autowired
	private RequestRateLimiter rateLimiter;

	@Autowired
	private RateLimitWindowRepository windowRepository;

	@Autowired
	private TransactionTemplate transactionTemplate;

	@Test
	void attemptsAreSharedAcrossInstances() {
		String key = "test:" + UUID.randomUUID();
		RequestRateLimiter otherInstance = new RequestRateLimiter(this.windowRepository);

		Optional<Duration> first = this.rateLimiter.acquire(key, 1, Duration.ofMinutes(1));
		Optional<Duration> second = this.transactionTemplate
				.execute(status -> otherInstance.acquire(key, 1, Duration.ofMinutes(1)));

		assertThat(first).isEmpty();
		assertThat(second).isPresent();
	}

	@Test
	void attemptsResetAfterWindowExpires() throws Exception {
		String key = "test:" + UUID.randomUUID();
		Duration window = Duration.ofMillis(500);

		assertThat(this.rateLimiter.acquire(key, 1, window)).isEmpty();
		assertThat(this.rateLimiter.acquire(key, 1, window)).isPresent();
		Thread.sleep(window.plusMillis(100));
		assertThat(this.rateLimiter.acquire(key, 1, window)).isEmpty();
	}

}
