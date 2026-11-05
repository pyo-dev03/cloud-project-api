package com.cloudprojecteam.cloud_project_api;

import static org.assertj.core.api.Assertions.assertThat;

import com.cloudprojecteam.cloud_project_api.common.AdminSessionCodec;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

/**
 * 실제 서버를 기동하여 관리자 세션 검증과 공통 인증 필터의 동작을 검증합니다.
 *
 * <p>다음 여섯 가지 시나리오를 검증합니다.
 *
 * <ol>
 * <li>유효한 세션으로 내 정보를 조회하면 허용 목록에 등록된 관리자 이름이 반환되는지 확인합니다.
 * <li>세션 쿠키가 없는 요청에 인증 실패 응답을 반환하는지 확인합니다.
 * <li>세션 값을 변조한 요청에 인증 실패 응답을 반환하는지 확인합니다.
 * <li>허용 목록에서 제외된 계정의 세션에 인증 실패 응답을 반환하는지 확인합니다.
 * <li>요청 처리기가 존재하지 않는 관리자 경로에도 인증 실패 응답을 반환하는지 확인합니다.
 * <li>로그인 경로가 공통 인증 필터의 적용 대상에서 제외되는지 확인합니다.
 * </ol>
 *
 * <p>네 가지 인증 실패 조건에서는 모두 동일한 에러 코드가 반환되는지 확인합니다. 세션 쿠키 만료 헤더와 공통 응답 헤더가
 * 포함되는지도 함께 검증합니다.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
		properties = { "admin.google-client-id=test-client-id",
				"admin.allowed-admins=Allowed Admin:allowed@example.com",
				"session.admin-signing-key=test-admin-signing-key" })
class AdminSessionTest {

	private static final HttpClient CLIENT = HttpClient.newHttpClient();

	private static final String COOKIE_NAME = "khu_admin_sid";

	@LocalServerPort
	private int port;

	@Autowired
	private AdminSessionCodec adminSessionCodec;

	@Test
	void validSessionReturnsAdminFromDirectory() throws Exception {
		HttpResponse<String> response = get("/api/admin/me", this.adminSessionCodec.encode("allowed@example.com"));

		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(response.body()).isEqualTo("{\"admin\":{\"name\":\"Allowed Admin\",\"email\":\"allowed@example.com\"}}");
		assertThat(response.headers().firstValue("Cache-Control")).hasValue("no-store");
		assertThat(response.headers().firstValue("Vary")).hasValue("API-Version");
	}

	@Test
	void missingSessionCookieIsRejected() throws Exception {
		assertAuthenticationFailed(get("/api/admin/me", null));
	}

	@Test
	void tamperedSessionCookieIsRejected() throws Exception {
		assertAuthenticationFailed(get("/api/admin/me", this.adminSessionCodec.encode("allowed@example.com") + "x"));
	}

	@Test
	void sessionOfAccountOutsideDirectoryIsRejected() throws Exception {
		assertAuthenticationFailed(get("/api/admin/me", this.adminSessionCodec.encode("outsider@example.com")));
	}

	@Test
	void adminPathWithoutHandlerIsRejectedBeforeDispatch() throws Exception {
		assertAuthenticationFailed(get("/api/admin/spaces", null));
	}

	@Test
	void loginPathIsExcludedFromAuthentication() throws Exception {
		HttpResponse<String> response = get("/api/admin/auth/google", null);

		assertThat(response.statusCode()).isNotEqualTo(401);
	}

	private void assertAuthenticationFailed(HttpResponse<String> response) {
		assertThat(response.statusCode()).isEqualTo(401);
		assertThat(response.body()).contains("AUTH_SESSION_INVALID");
		assertThat(response.headers().firstValue("Set-Cookie")).get()
				.asString()
				.startsWith(COOKIE_NAME + "=;")
				.contains("Max-Age=0");
		assertThat(response.headers().firstValue("Cache-Control")).hasValue("no-store");
		assertThat(response.headers().firstValue("Vary")).hasValue("API-Version");
	}

	private HttpResponse<String> get(String path, String sessionValue) throws Exception {
		HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + this.port + path)).GET();
		if (sessionValue != null) {
			request.header("Cookie", COOKIE_NAME + "=" + sessionValue);
		}
		return CLIENT.send(request.build(), HttpResponse.BodyHandlers.ofString());
	}

}
