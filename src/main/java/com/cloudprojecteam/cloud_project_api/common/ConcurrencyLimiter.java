package com.cloudprojecteam.cloud_project_api.common;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Component;

/**
 * 동일한 작업의 최대 동시 실행 건수를 제한합니다. 실행 가능한 자리가 없으면 지정된 시간 동안 대기하고, 대기
 * 시간이 지나도 자리를 확보하지 못하면 실패를 반환합니다.
 *
 * <p>제한 결과를 HTTP 응답으로 변환하는 책임은 호출부에 둡니다. 기존 요청 횟수 제한기와 동일한 규약을 따르지만,
 * 일정 시간 동안 발생한 요청 수가 아닌 현재 실행 중인 작업 수를 제한합니다.
 *
 * <p>실행 권한을 확보한 호출부는 작업이 끝난 후 반드시 반납해야 합니다. 반납하지 않으면 사용 가능한 실행 건수가
 * 줄어든 상태로 유지됩니다.
 */
@Component
public class ConcurrencyLimiter {

	private final Map<String, Semaphore> permitsByKey = new ConcurrentHashMap<>();

	public boolean tryAcquire(String key, int permits, Duration timeout) {
		Semaphore semaphore = this.permitsByKey.computeIfAbsent(key, ignored -> new Semaphore(permits));
		try {
			return semaphore.tryAcquire(timeout.toMillis(), TimeUnit.MILLISECONDS);
		}
		catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
			return false;
		}
	}

	public void release(String key) {
		Semaphore semaphore = this.permitsByKey.get(key);
		if (semaphore != null) {
			semaphore.release();
		}
	}

}
