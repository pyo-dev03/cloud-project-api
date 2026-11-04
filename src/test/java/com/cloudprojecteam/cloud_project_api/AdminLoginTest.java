package com.cloudprojecteam.cloud_project_api;

import static org.assertj.core.api.Assertions.assertThat;

import com.cloudprojecteam.cloud_project_api.common.AdminSessionCodec;
import com.cloudprojecteam.cloud_project_api.common.ApiException;
import com.cloudprojecteam.cloud_project_api.common.ErrorCode;
import com.cloudprojecteam.cloud_project_api.infrastructure.AdminIdTokenVerifier;
import com.cloudprojecteam.cloud_project_api.infrastructure.VerifiedGoogleAccount;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;

/**
 * 실제 서버를 기동하여 관리자 로그인 API를 검증합니다. Google ID 토큰 검증에는 외부 호출이 필요하므로 테스트에서는
 * {@link AdminIdTokenVerifier}의 대체 구현을 등록하여 검증 결과를 제어합니다.
 *
 * <p>다음 여섯 가지 동작을 검증합니다.
 *
 * <ol>
 * <li>허용된 계정으로 로그인하면 세션 쿠키가 발급되고 허용 목록에 등록된 이름이 반환되는지 확인합니다.
 * <li>발급된 세션 값이 서명 검증을 통과하고, 값을 변조하면 거부되는지 확인합니다.
 * <li>허용 목록에 없는 계정은 권한 없음 응답을 받고, 세션 쿠키와 계정 정보가 응답에 포함되지 않는지 확인합니다.
 * <li>유효하지 않은 ID 토큰에 대해 인증 실패 응답을 반환하는지 확인합니다.
 * <li>Google 공개키 조회에 실패하면 외부 의존 서비스 장애 응답과 재시도 안내 헤더를 반환하는지 확인합니다.
 * <li>빈 토큰에 대해 검증 실패 응답을 반환하는지 확인합니다.
 * </ol>
 */
@Import({ TestcontainersConfiguration.class, AdminLoginTest.StubVerifierConfiguration.class })
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
		properties = { "admin.google-client-id=test-client-id",
				"admin.allowed-admins=Allowed Admin:allowed@example.com",
				"admin.login-rate-limit.max-attempts=50", "admin.login-rate-limit.window=1m",
				"session.admin-signing-key=test-admin-signing-key" })
class AdminLoginTest {

	private static final HttpClient CLIENT = HttpClient.newHttpClient();

	@LocalServerPort
	private int port;

	@Autowired
	private StubAdminIdTokenVerifier verifier;

	@Autowired
	private AdminSessionCodec adminSessionCodec;

	@Test
	void allowedAccountReceivesSessionCookieAndDirectoryName() throws Exception {
		this.verifier.respondWith(new VerifiedGoogleAccount("allowed@example.com", null));

		HttpResponse<String> response = login("{\"idToken\":\"valid-token\"}");

		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(response.body()).contains("\"name\":\"Allowed Admin\"").contains("\"email\":\"allowed@example.com\"");
		String setCookie = response.headers().firstValue("Set-Cookie").orElseThrow();
		assertThat(setCookie).startsWith("khu_admin_sid=")
				.contains("Max-Age=2592000")
				.contains("HttpOnly")
				.contains("Secure")
				.contains("SameSite=Lax");
	}

	@Test
	void issuedSessionValueDecodesToAdminEmail() throws Exception {
		this.verifier.respondWith(new VerifiedGoogleAccount("allowed@example.com", null));

		HttpResponse<String> response = login("{\"idToken\":\"valid-token\"}");

		String sessionValue = response.headers()
				.firstValue("Set-Cookie")
				.orElseThrow()
				.split(";", 2)[0]
				.substring("khu_admin_sid=".length());
		assertThat(this.adminSessionCodec.decode(sessionValue)).get()
				.extracting("email")
				.isEqualTo("allowed@example.com");
		assertThat(this.adminSessionCodec.decode(sessionValue + "x")).isEmpty();
	}

	@Test
	void accountOutsideDirectoryIsRejectedWithoutSessionCookie() throws Exception {
		this.verifier.respondWith(new VerifiedGoogleAccount("outsider@example.com", null));

		HttpResponse<String> response = login("{\"idToken\":\"valid-token\"}");

		assertThat(response.statusCode()).isEqualTo(403);
		assertThat(response.body()).contains("ADMIN_NOT_ALLOWED").doesNotContain("outsider@example.com");
		assertThat(response.headers().firstValue("Set-Cookie")).isEmpty();
	}

	@Test
	void invalidTokenReturnsAuthenticationFailure() throws Exception {
		this.verifier.failWith(new ApiException(ErrorCode.AUTH_INVALID_GOOGLE_TOKEN));

		HttpResponse<String> response = login("{\"idToken\":\"invalid-token\"}");

		assertThat(response.statusCode()).isEqualTo(401);
		assertThat(response.body()).contains("AUTH_INVALID_GOOGLE_TOKEN");
	}

	@Test
	void publicKeyLookupFailureReturnsServiceUnavailable() throws Exception {
		this.verifier.failWith(new ApiException(ErrorCode.COMMON_SERVICE_UNAVAILABLE));

		HttpResponse<String> response = login("{\"idToken\":\"valid-token\"}");

		assertThat(response.statusCode()).isEqualTo(503);
		assertThat(response.body()).contains("COMMON_SERVICE_UNAVAILABLE");
		assertThat(response.headers().firstValue("Retry-After")).isPresent();
	}

	@Test
	void blankTokenFailsValidation() throws Exception {
		HttpResponse<String> response = login("{\"idToken\":\" \"}");

		assertThat(response.statusCode()).isEqualTo(400);
		assertThat(response.body()).contains("COMMON_VALIDATION_FAILED").contains("\"field\":\"idToken\"");
	}

	private HttpResponse<String> login(String body) throws Exception {
		return CLIENT.send(HttpRequest.newBuilder(URI.create("http://localhost:" + this.port + "/api/admin/auth/google"))
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(body))
				.build(), HttpResponse.BodyHandlers.ofString());
	}

	@TestConfiguration(proxyBeanMethods = false)
	static class StubVerifierConfiguration {

		@Bean
		@Primary
		StubAdminIdTokenVerifier stubAdminIdTokenVerifier() {
			return new StubAdminIdTokenVerifier();
		}

	}

	static class StubAdminIdTokenVerifier implements AdminIdTokenVerifier {

		private VerifiedGoogleAccount account;

		private RuntimeException failure;

		void respondWith(VerifiedGoogleAccount account) {
			this.account = account;
			this.failure = null;
		}

		void failWith(RuntimeException failure) {
			this.account = null;
			this.failure = failure;
		}

		@Override
		public VerifiedGoogleAccount verify(String idToken) {
			if (this.failure != null) {
				throw this.failure;
			}
			return Optional.ofNullable(this.account)
					.orElseThrow(() -> new ApiException(ErrorCode.AUTH_INVALID_GOOGLE_TOKEN));
		}

	}

}
