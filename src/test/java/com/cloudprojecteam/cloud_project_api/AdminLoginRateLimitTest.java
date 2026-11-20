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
 * 관리자 로그인 API의 요청 횟수 제한과 클라이언트 IP 주소 판별을 검증합니다.
 *
 * <p>허용 횟수를 1회로 설정하고 동일한 IP 주소에서 두 번 요청해, 두 번째 요청에서 횟수 제한 응답과 재시도 안내 헤더가
 * 반환되는지 확인합니다.
 *
 * <p>전달 헤더는 Tomcat에서 처리하므로 실제 서버를 실행해 검증합니다. 헤더 앞부분의 주소만 다르면 같은 클라이언트로,
 * 마지막 주소가 다르면 다른 클라이언트로 판별되는지 확인합니다.
 *
 * <p>허용 횟수를 다른 테스트와 다르게 설정해야 하므로 별도 테스트 클래스로 분리합니다.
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

	@Test
	void forwardedClientAddressIgnoresSpoofedEntries() throws Exception {
		HttpResponse<String> first = login("1.2.3.4, 203.0.113.10");
		HttpResponse<String> spoofed = login("5.6.7.8, 203.0.113.10");
		HttpResponse<String> otherClient = login("1.2.3.4, 203.0.113.11");

		assertThat(first.statusCode()).isEqualTo(200);
		assertThat(spoofed.statusCode()).isEqualTo(429);
		assertThat(otherClient.statusCode()).isEqualTo(200);
	}

	private HttpResponse<String> login() throws Exception {
		return CLIENT.send(loginRequest().build(), HttpResponse.BodyHandlers.ofString());
	}

	private HttpResponse<String> login(String forwardedFor) throws Exception {
		return CLIENT.send(loginRequest().header("X-Forwarded-For", forwardedFor).build(),
				HttpResponse.BodyHandlers.ofString());
	}

	private HttpRequest.Builder loginRequest() {
		return HttpRequest.newBuilder(URI.create("http://localhost:" + this.port + "/api/admin/auth/google"))
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString("{\"idToken\":\"valid-token\"}"));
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
