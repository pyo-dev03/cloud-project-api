package com.cloudprojecteam.cloud_project_api.common;

import com.cloudprojecteam.cloud_project_api.config.SessionProperties;
import java.time.Duration;
import java.util.UUID;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseCookie.ResponseCookieBuilder;
import org.springframework.stereotype.Component;

/**
 * 사용자 세션 쿠키와 관리자 세션 쿠키를 공통 속성으로 생성합니다. 두 쿠키 모두 전체 경로에 적용하며, 스크립트
 * 접근과 암호화되지 않은 연결을 통한 전송을 차단하고, 다른 사이트에서 시작된 요청에는 전송되지 않도록 설정합니다.
 *
 * <p>쿠키별 차이는 만료 기간뿐이며, 각각 설정값으로 관리합니다.
 *
 * <p>관리자 세션 쿠키의 발급 및 만료 처리는 관리자 로그인 작업에서 구현합니다. 이번 작업에서는 두 쿠키의 속성을 한
 * 곳에서 관리할 수 있도록 생성 로직을 함께 작성합니다.
 */
@Component
public class SessionCookieFactory {

	public static final String USER_SESSION_COOKIE_NAME = "khu_sid";

	public static final String ADMIN_SESSION_COOKIE_NAME = "khu_admin_sid";

	private final SessionProperties sessionProperties;

	SessionCookieFactory(SessionProperties sessionProperties) {
		this.sessionProperties = sessionProperties;
	}

	public ResponseCookie userSessionCookie(UUID deviceId) {
		return sessionCookie(USER_SESSION_COOKIE_NAME, deviceId.toString())
				.maxAge(sessionProperties.userMaxAge())
				.build();
	}

	public ResponseCookie adminSessionCookie(String sessionId) {
		return sessionCookie(ADMIN_SESSION_COOKIE_NAME, sessionId)
				.maxAge(sessionProperties.adminMaxAge())
				.build();
	}

	public ResponseCookie expiredAdminSessionCookie() {
		return sessionCookie(ADMIN_SESSION_COOKIE_NAME, "")
				.maxAge(Duration.ZERO)
				.build();
	}

	private ResponseCookieBuilder sessionCookie(String name, String value) {
		return ResponseCookie.from(name, value)
				.path("/")
				.httpOnly(true)
				.secure(true)
				.sameSite("Lax");
	}

}
