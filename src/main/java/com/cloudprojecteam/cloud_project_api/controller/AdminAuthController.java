package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.common.AdminSessionCodec;
import com.cloudprojecteam.cloud_project_api.common.SessionCookieFactory;
import com.cloudprojecteam.cloud_project_api.domain.Admin;
import com.cloudprojecteam.cloud_project_api.service.AdminLoginLimiter;
import com.cloudprojecteam.cloud_project_api.service.AdminLoginService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 관리자 로그인 요청을 처리하고 세션 쿠키와 관리자 정보를 응답합니다.
 *
 * <p>세션 값 생성과 쿠키 속성 설정은 각각 별도의 구성 요소에 위임하며, 컨트롤러는 이를 조합하여 HTTP 응답을
 * 생성합니다. 쿠키의 유효 기간과 세션 값의 만료 시각은 동일한 설정값을 기준으로 적용합니다.
 *
 * <p>클라이언트 IP 주소를 로그인 요청 횟수 제한의 키로 사용합니다. 토큰 검증 과정에서 외부 호출이 발생하므로 로그인
 * 처리 전에 요청 횟수 제한을 먼저 확인합니다.
 *
 * <p>관리자 내 정보 조회에서는 공통 인증 필터가 확인한 관리자 정보를 그대로 반환합니다. 세션 검증과 허용 목록 조회는
 * 필터 단계에서 완료되므로 컨트롤러는 응답 모델로 변환하는 역할만 담당합니다.
 *
 * <p>로그아웃 요청을 받으면 세션 쿠키를 즉시 만료 처리하고 응답 본문 없이 반환합니다.
 *
 * <p>별도의 세션 저장소를 사용하지 않으므로 서버에서 삭제할 세션 상태가 없습니다. 따라서 세션 쿠키가 없거나
 * 이미 만료된 경우에도 동일한 성공 응답을 반환합니다.
 *
 * <p>인증 실패 응답에서 사용하는 쿠키 생성기를 재사용하여 만료 쿠키의 속성을 일관되게 관리합니다.
 */
@RestController
public class AdminAuthController {

	private final AdminLoginLimiter adminLoginLimiter;

	private final AdminLoginService adminLoginService;

	private final AdminSessionCodec adminSessionCodec;

	private final SessionCookieFactory sessionCookieFactory;

	AdminAuthController(AdminLoginLimiter adminLoginLimiter, AdminLoginService adminLoginService,
			AdminSessionCodec adminSessionCodec, SessionCookieFactory sessionCookieFactory) {
		this.adminLoginLimiter = adminLoginLimiter;
		this.adminLoginService = adminLoginService;
		this.adminSessionCodec = adminSessionCodec;
		this.sessionCookieFactory = sessionCookieFactory;
	}

	@PostMapping("/api/admin/auth/google")
	ResponseEntity<AdminLoginResponse> login(@Valid @RequestBody AdminLoginRequest request,
			HttpServletRequest httpRequest) {
		this.adminLoginLimiter.acquire(httpRequest.getRemoteAddr());
		Admin admin = this.adminLoginService.login(request.idToken());
		String sessionValue = this.adminSessionCodec.encode(admin.email());
		return ResponseEntity.ok()
				.header(HttpHeaders.SET_COOKIE,
						this.sessionCookieFactory.adminSessionCookie(sessionValue).toString())
				.body(new AdminLoginResponse(AdminInfo.from(admin)));
	}

	@PostMapping("/api/admin/auth/logout")
	ResponseEntity<Void> logout() {
		return ResponseEntity.noContent()
				.header(HttpHeaders.SET_COOKIE,
						this.sessionCookieFactory.expiredAdminSessionCookie().toString())
				.build();
	}

	@GetMapping("/api/admin/me")
	CurrentAdminResponse getMe(Admin admin) {
		return new CurrentAdminResponse(AdminInfo.from(admin));
	}

}
