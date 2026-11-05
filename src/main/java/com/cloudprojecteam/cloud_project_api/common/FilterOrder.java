package com.cloudprojecteam.cloud_project_api.common;

import org.springframework.core.Ordered;

/**
 * 필터 빈의 실행 순서를 한곳에서 관리합니다. 필터 간 실행 순서가 응답 내용에 영향을 주므로 각 필터에 분산하지 않고 이
 * 클래스에서 정의합니다.
 *
 * <p>접근 로그 필터는 전체 요청 처리 시간과 최종 HTTP 상태 코드를 기록해야 하므로 가장 바깥에서 실행합니다.
 * 프레임워크가 HTTP 요청 지표 수집 필터를 다음 순위에 등록하므로 해당 순서는 비워 둡니다.
 *
 * <p>공통 응답 헤더 필터는 관리자 인증 필터보다 바깥에서 실행해야 합니다. 인증 필터는 요청을 거부할 때 응답을 직접
 * 작성하므로, 공통 헤더 필터가 먼저 실행되지 않으면 인증 실패 응답에서 해당 헤더가 누락될 수 있습니다.
 *
 * <p>실행 순서를 지정하지 않은 필터 빈에는 가장 낮은 우선순위가 적용됩니다. 따라서 상대적인 실행 순서가 응답에 영향을
 * 주는 필터에는 순서를 명시합니다.
 */
public final class FilterOrder {

	public static final int REQUEST_LOGGING = Ordered.HIGHEST_PRECEDENCE;

	public static final int API_RESPONSE_HEADER = Ordered.HIGHEST_PRECEDENCE + 2;

	public static final int ADMIN_AUTHENTICATION = Ordered.HIGHEST_PRECEDENCE + 3;

	private FilterOrder() {
	}

}
