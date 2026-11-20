package com.cloudprojecteam.cloud_project_api.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * 하나의 요청 횟수 제한 키에 대한 현재 시간 창을 나타냅니다.
 *
 * <p>동시 요청을 고려해 요청 횟수는 데이터베이스의 단일 쿼리로 갱신합니다. 이 객체는 갱신된 기록을 기준으로 허용 횟수
 * 초과 여부와 남은 대기 시간을 판단합니다.
 */
@Entity
@Table(name = "rate_limit_windows")
public class RateLimitWindow {

	@Id
	private UUID id;

	@Column(name = "limit_key")
	private String limitKey;

	private int attempts;

	@Column(name = "expires_at")
	private OffsetDateTime expiresAt;

	protected RateLimitWindow() {
	}

	public boolean exceeds(int maxAttempts) {
		return this.attempts > maxAttempts;
	}

	public Duration retryAfter(OffsetDateTime now) {
		return Duration.between(now, this.expiresAt);
	}

}
