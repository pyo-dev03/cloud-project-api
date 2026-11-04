package com.cloudprojecteam.cloud_project_api;

import static org.assertj.core.api.Assertions.assertThat;

import com.cloudprojecteam.cloud_project_api.infrastructure.AdminIdTokenVerifier;
import com.cloudprojecteam.cloud_project_api.infrastructure.VerifiedGoogleAccount;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;

/**
 * 관리자 로그인 API의 요청 횟수 제한을 검증합니다.
 *
 * <p>허용 횟수를 1회로 설정한 후 동일한 출처 IP 주소에서 두 번 요청합니다. 두 번째 요청에서 횟수 제한 응답과 재시도
 * 안내 헤더가 반환되는지 확인합니다.
 *
 * <p>요청 제한 기록은 애플리케이션 메모리에 유지되어 다른 테스트에 영향을 줄 수 있으므로 별도 테스트 클래스로
 * 분리합니다.
 */
@Import({ TestcontainersConfiguration.class, AdminLoginRateLimitTest.AllowedVerifierConfiguration.class })
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
		properties = { "admin.google-client-id=test-client-id",
				"admin.allowed-admins=Allowed Admin:allowed@example.com",
				"admin.login-rate-limit.max-attempts=1", "admin.login-rate-limit.window=1m",
				"session.admin-signing-key=test-admin-signing-key" })
class AdminLoginRateLimitTest {

	private static final HttpClient CLIENT = HttpClient.newHttpClient();

	@LocalServerPort
	private int port;

	@Test
	void secondAttemptFromSameAddressIsRateLimited() throws Exception {
		HttpResponse<String> first = login();
		HttpResponse<String> second = login();

		assertThat(first.statusCode()).isEqualTo(200);
		assertThat(second.statusCode()).isEqualTo(429);
		assertThat(second.body()).contains("COMMON_RATE_LIMITED");
		assertThat(second.headers().firstValue("Retry-After")).isPresent();
	}

	private HttpResponse<String> login() throws Exception {
		return CLIENT.send(HttpRequest.newBuilder(URI.create("http://localhost:" + this.port + "/api/admin/auth/google"))
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString("{\"idToken\":\"valid-token\"}"))
				.build(), HttpResponse.BodyHandlers.ofString());
	}

	@TestConfiguration(proxyBeanMethods = false)
	static class AllowedVerifierConfiguration {

		@Bean
		@Primary
		AdminIdTokenVerifier allowedAdminIdTokenVerifier() {
			return idToken -> new VerifiedGoogleAccount("allowed@example.com", null);
		}

	}

}
