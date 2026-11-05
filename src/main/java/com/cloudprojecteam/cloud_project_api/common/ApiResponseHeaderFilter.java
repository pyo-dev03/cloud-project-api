package com.cloudprojecteam.cloud_project_api.common;

import com.cloudprojecteam.cloud_project_api.config.ApiVersionConfig;
import jakarta.servlet.FilterChain;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.core.Ordered;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 모든 API 응답에 캐시 저장을 금지하는 헤더와 API 버전에 따른 응답 차이를 명시하는 헤더를 설정합니다. 두 헤더는
 * 프레임워크의 기본 설정에 의존하지 않고 모든 대상 응답에 적용합니다.
 *
 * <p>적용 대상은 {@code /api} 하위 요청입니다. API 문서와 상태 확인 경로는 대상에서 제외합니다.
 *
 * <p>에러 응답에도 동일한 헤더를 적용하도록 에러 디스패치에서 필터를 실행합니다. 에러 디스패치에서는 요청 경로가
 * 에러 처리 경로로 변경되므로, 서블릿 컨테이너가 제공하는 원래 요청 경로를 기준으로 적용 여부를 판단합니다.
 *
 * <p>관리자 인증 필터보다 바깥에서 실행되도록 순서를 명시합니다. 인증 실패 응답에도 두 개의 공통 응답 헤더가
 * 포함되어야 하기 때문입니다.
 */
@Component
public class ApiResponseHeaderFilter extends OncePerRequestFilter implements Ordered {

	private static final String API_PATH_PREFIX = "/api/";

	private static final String CACHE_CONTROL_VALUE = CacheControl.noStore().getHeaderValue();

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		response.setHeader(HttpHeaders.CACHE_CONTROL, CACHE_CONTROL_VALUE);
		response.setHeader(HttpHeaders.VARY, ApiVersionConfig.API_VERSION_HEADER);
		filterChain.doFilter(request, response);
	}

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		return !requestedPath(request).startsWith(API_PATH_PREFIX);
	}

	@Override
	protected boolean shouldNotFilterErrorDispatch() {
		return false;
	}

	@Override
	public int getOrder() {
		return FilterOrder.API_RESPONSE_HEADER;
	}

	private String requestedPath(HttpServletRequest request) {
		Object errorRequestUri = request.getAttribute(RequestDispatcher.ERROR_REQUEST_URI);
		return errorRequestUri instanceof String uri ? uri : request.getRequestURI();
	}

}
