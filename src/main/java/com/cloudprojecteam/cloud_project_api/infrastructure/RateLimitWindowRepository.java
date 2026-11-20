package com.cloudprojecteam.cloud_project_api.infrastructure;

import com.cloudprojecteam.cloud_project_api.domain.RateLimitWindow;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface RateLimitWindowRepository extends Repository<RateLimitWindow, UUID> {

	/**
	 * 요청 1회를 기록합니다. 기존 기록이 없으면 새 시간 창을 생성하고, 시간 창이 만료되었으면 요청 횟수와 만료 시각을
	 * 초기화합니다. 시간 창이 유효하면 요청 횟수만 증가시킵니다.
	 *
	 * <p>여러 인스턴스가 동일한 키를 동시에 갱신하더라도 PostgreSQL에서 삽입 또는 갱신을 원자적으로 처리합니다.
	 *
	 * <p>갱신 후 영속성 컨텍스트는 초기화하지 않습니다. 동일한 트랜잭션에서 갱신 전에 해당 엔티티를 조회하는 경로가
	 * 없으므로, 이후 조회 시 데이터베이스의 최신 값을 읽습니다.
	 */
	@Modifying
	@Query(value = """
			insert into rate_limit_windows (id, limit_key, attempts, expires_at)
			values (:id, :limitKey, 1, :expiresAt)
			on conflict (limit_key) do update
			set attempts = case when rate_limit_windows.expires_at <= :now then 1
					else rate_limit_windows.attempts + 1 end,
				expires_at = case when rate_limit_windows.expires_at <= :now then excluded.expires_at
					else rate_limit_windows.expires_at end
			""", nativeQuery = true)
	void recordAttempt(UUID id, String limitKey, OffsetDateTime now, OffsetDateTime expiresAt);

	Optional<RateLimitWindow> findByLimitKey(String limitKey);

	/**
	 * 만료 시각이 지난 기록을 단일 삭제 쿼리로 삭제합니다.
	 */
	@Modifying
	@Query("delete from RateLimitWindow rateLimitWindow where rateLimitWindow.expiresAt <= :now")
	void deleteExpired(OffsetDateTime now);

}
