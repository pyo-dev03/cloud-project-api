package com.cloudprojecteam.cloud_project_api.common;

import com.cloudprojecteam.cloud_project_api.domain.Admin;
import com.cloudprojecteam.cloud_project_api.service.AdminSessionAuthenticator;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Optional;
import java.util.Set;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.WebUtils;

/**
 * 로그인과 로그아웃을 제외한 모든 관리자 요청에서 세션을 검증하고, 인증된 관리자 정보를 요청 처리기에 전달합니다.
 *
 * <p>관리자 인증은 인터셉터가 아닌 서블릿 필터에서 처리합니다. Spring Framework 공식 문서에서는 인터셉터를 보안
 * 계층으로 사용하는 것을 권장하지 않으며, 서블릿 필터 체인에 통합된 방식을 권장합니다. 필터는 요청 처리기가 선택되기
 * 전에 실행되므로 처리기 매핑 결과에 의존하지 않고 인증을 적용할 수 있습니다.
 *
 * <p>관리자 경로 전체를 인증 대상으로 지정하고, 인증 없이 접근할 수 있는 경로만 정확히 일치하는 목록으로 제외합니다.
 * 인증이 필요한 경로를 개별적으로 나열하지 않아 경로 설정이 누락되더라도 기본적으로 인증을 요구하도록 구성합니다. 따라서
 * 새로운 관리자 API가 추가되어도 인증 없이 접근할 수 있는 경로가 생기지 않습니다.
 *
 * <p>요청 처리기가 존재하지 않는 관리자 경로도 인증 대상에 포함합니다. 인증되지 않은 요청에는 경로의 존재 여부와
 * 관계없이 인증 실패 응답을 반환하여 관리자 API의 경로 정보를 노출하지 않습니다.
 *
 * <p>인증에 실패하면 세션 쿠키를 만료 처리하고 공통 인증 실패 응답을 반환합니다. 인증에 성공하면 관리자 정보를 요청
 * 속성에 저장한 후 다음 필터로 요청을 전달합니다.
 */
@Component
public class AdminAuthenticationFilter extends OncePerRequestFilter implements Ordered {

	public static final String AUTHENTICATED_ADMIN = AdminAuthenticationFilter.class.getName() + ".AUTHENTICATED_ADMIN";

	private static final String ADMIN_PATH_PREFIX = "/api/admin/";

	private static final Set<String> UNAUTHENTICATED_PATHS = Set.of("/api/admin/auth/google",
			"/api/admin/auth/logout");

	private final AdminSessionAuthenticator adminSessionAuthenticator;

	private final SessionCookieFactory sessionCookieFactory;

	private final ApiErrorResponseWriter apiErrorResponseWriter;

	AdminAuthenticationFilter(AdminSessionAuthenticator adminSessionAuthenticator,
			SessionCookieFactory sessionCookieFactory, ApiErrorResponseWriter apiErrorResponseWriter) {
		this.adminSessionAuthenticator = adminSessionAuthenticator;
		this.sessionCookieFactory = sessionCookieFactory;
		this.apiErrorResponseWriter = apiErrorResponseWriter;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		Optional<Admin> admin = this.adminSessionAuthenticator.authenticate(sessionValue(request));
		if (admin.isEmpty()) {
			rejectUnauthenticated(response);
			return;
		}
		request.setAttribute(AUTHENTICATED_ADMIN, admin.get());
		filterChain.doFilter(request, response);
	}

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		String path = request.getRequestURI();
		return !path.startsWith(ADMIN_PATH_PREFIX) || UNAUTHENTICATED_PATHS.contains(path);
	}

	@Override
	public int getOrder() {
		return FilterOrder.ADMIN_AUTHENTICATION;
	}

	private String sessionValue(HttpServletRequest request) {
		Cookie cookie = WebUtils.getCookie(request, SessionCookieFactory.ADMIN_SESSION_COOKIE_NAME);
		return cookie != null ? cookie.getValue() : null;
	}

	private void rejectUnauthenticated(HttpServletResponse response) throws IOException {
		response.addHeader(HttpHeaders.SET_COOKIE,
				this.sessionCookieFactory.expiredAdminSessionCookie().toString());
		this.apiErrorResponseWriter.write(response, ErrorCode.AUTH_SESSION_INVALID);
	}

}
