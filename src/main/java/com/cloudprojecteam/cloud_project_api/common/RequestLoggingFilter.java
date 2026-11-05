package com.cloudprojecteam.cloud_project_api.common;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 요청마다 추적 식별자를 부여하고 접근 로그를 한 줄로 기록합니다.
 *
 * <p>추적 식별자를 MDC에 저장해 요청 처리 중 발생하는 로그에 동일한 식별자가 포함되도록 합니다. 이를 통해 접근
 * 로그와 예외 로그를 연결해 하나의 요청을 추적할 수 있습니다.
 *
 * <p>적용 대상은 {@code /api} 하위 요청입니다. API 문서와 상태 확인 경로는 제외합니다. 특히 상태 확인 경로는
 * 배포 과정에서 반복 호출되므로 접근 로그에 불필요한 기록이 쌓이지 않도록 제외합니다.
 *
 * <p>필터 체인에서 가장 먼저 실행되도록 우선순위를 설정합니다. 전체 요청 처리 시간과 최종 응답 상태 코드를
 * 기록하려면 다른 필터보다 바깥에서 실행되어야 하기 때문입니다.
 *
 * <p>추적 식별자 생성과 접근 로그 기록은 하나의 클래스에서 처리합니다. 두 작업 모두 요청의 시작부터 종료까지 동일한
 * 범위를 다루며, MDC 정리 책임을 분리하면 정리가 누락될 수 있기 때문입니다.
 *
 * <p>접근 로그에는 요청 메서드, 요청 경로, 응답 상태 코드, 처리 시간을 기록합니다. 쿼리 문자열에는 좌표가 포함될
 * 수 있으므로 기록하지 않으며, 쿠키와 요청 헤더도 제외합니다. 추적 식별자는 로그 패턴에서 출력하므로 접근 로그
 * 메시지에 중복으로 포함하지 않습니다.
 *
 * <p>비동기 디스패치는 처리 대상에서 제외합니다. 비동기 처리기를 도입하면 최초 디스패치 구간의 처리 시간만
 * 측정되므로, 도입 시점에 필터의 적용 범위를 다시 검토해야 합니다.
 */
@Component
public class RequestLoggingFilter extends OncePerRequestFilter implements Ordered {

	public static final String TRACE_ID = "traceId";

	private static final String API_PATH_PREFIX = "/api/";

	private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		MDC.put(TRACE_ID, UUID.randomUUID().toString());
		long startedAt = System.nanoTime();
		try {
			filterChain.doFilter(request, response);
		}
		finally {
			log.info("method={} path={} status={} durationMs={}", request.getMethod(), request.getRequestURI(),
					response.getStatus(), TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt));
			MDC.remove(TRACE_ID);
		}
	}

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		return !request.getRequestURI().startsWith(API_PATH_PREFIX);
	}

	@Override
	public int getOrder() {
		return FilterOrder.REQUEST_LOGGING;
	}

}
