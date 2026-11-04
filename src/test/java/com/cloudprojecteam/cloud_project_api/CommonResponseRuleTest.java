package com.cloudprojecteam.cloud_project_api;

import static org.assertj.core.api.Assertions.assertThat;

import com.cloudprojecteam.cloud_project_api.common.DeviceSession;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 실제 서버를 기동해 모든 API 응답에 적용되는 공통 규칙을 검증합니다.
 *
 * <p>다음 다섯 가지 항목을 검증합니다.
 *
 * <ol>
 * <li>성공 응답과 에러 응답에 공통 응답 헤더가 포함되는지 확인합니다.
 * <li>{@code API-Version} 헤더를 생략하면 기본 버전으로 처리되는지 확인합니다.
 * <li>지원하지 않는 API 버전에 대해 명세에 정의된 에러 응답이 반환되는지 확인합니다.
 * <li>요청 본문의 문자열에서 앞뒤 공백이 제거되는지 확인합니다.
 * <li>세션 쿠키가 명세에 정의된 속성으로 발급되는지 확인합니다.
 * </ol>
 *
 * <p>테스트 전용 처리기를 등록해 검증합니다. 공통 규칙은 특정 API에 종속되지 않으므로 실제 API 구현 전에
 * 독립적으로 검증할 수 있도록 구성합니다.
 *
 * <p>에러 응답은 서블릿 컨테이너의 에러 처리 과정을 거치므로 실제 서버를 기동해야 검증할 수 있습니다. 요청과 응답을
 * 가로채는 방식만으로는 해당 처리 경로를 확인할 수 없습니다.
 */
@Import({ TestcontainersConfiguration.class, CommonResponseRuleTest.ProbeConfiguration.class })
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CommonResponseRuleTest {

	private static final HttpClient CLIENT = HttpClient.newHttpClient();

	@LocalServerPort
	private int port;

	@Test
	void successResponseCarriesCommonHeaders() throws Exception {
		HttpResponse<String> response = send("/api/probe", null, null);

		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(response.headers().firstValue("Cache-Control")).hasValue("no-store");
		assertThat(response.headers().firstValue("Vary")).hasValue("API-Version");
	}

	@Test
	void errorResponseCarriesCommonHeaders() throws Exception {
		HttpResponse<String> response = send("/api/missing", null, null);

		assertThat(response.statusCode()).isEqualTo(404);
		assertThat(response.headers().firstValue("Cache-Control")).hasValue("no-store");
		assertThat(response.headers().firstValue("Vary")).hasValue("API-Version");
	}

	@Test
	void unsupportedApiVersionReturnsCommonErrorResponse() throws Exception {
		HttpResponse<String> response = send("/api/probe", "API-Version", "3");

		assertThat(response.statusCode()).isEqualTo(400);
		assertThat(response.body()).contains("COMMON_INVALID_API_VERSION");
		assertThat(response.headers().firstValue("Cache-Control")).hasValue("no-store");
		assertThat(response.headers().firstValue("Vary")).hasValue("API-Version");
	}

	@Test
	void requestStringsAreStrippedAndBlankBecomesNull() throws Exception {
		assertThat(echo("\"  hello  \"")).isEqualTo("{\"value\":\"hello\"}");
		assertThat(echo("\"   \"")).isEqualTo("{\"value\":null}");
	}

	@Test
	void deviceSessionCookieIsIssuedWhenRequestHasNoCookie() throws Exception {
		HttpResponse<String> response = send("/api/probe/session", null, null);

		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(response.headers().firstValue("Set-Cookie")).isPresent();
		String setCookie = response.headers().firstValue("Set-Cookie").orElseThrow();
		assertThat(setCookie).startsWith("khu_sid=")
				.contains("Path=/")
				.contains("Max-Age=31536000")
				.contains("HttpOnly")
				.contains("Secure")
				.contains("SameSite=Lax");
	}

	@Test
	void deviceSessionCookieIsReusedWhenRequestHasCookie() throws Exception {
		UUID deviceId = UUID.randomUUID();

		HttpResponse<String> response = send("/api/probe/session", "Cookie", "khu_sid=" + deviceId);

		assertThat(response.body()).contains(deviceId.toString());
	}

	private String echo(String jsonValue) throws Exception {
		HttpResponse<String> response = CLIENT.send(HttpRequest.newBuilder(uri("/api/probe/echo"))
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString("{\"value\":" + jsonValue + "}"))
				.build(), HttpResponse.BodyHandlers.ofString());

		assertThat(response.statusCode()).isEqualTo(200);
		return response.body();
	}

	private HttpResponse<String> send(String path, String headerName, String headerValue) throws Exception {
		HttpRequest.Builder builder = HttpRequest.newBuilder(uri(path)).GET();
		if (headerName != null) {
			builder.header(headerName, headerValue);
		}
		return CLIENT.send(builder.build(), HttpResponse.BodyHandlers.ofString());
	}

	private URI uri(String path) {
		return URI.create("http://localhost:" + this.port + path);
	}

	@TestConfiguration(proxyBeanMethods = false)
	static class ProbeConfiguration {

		@Bean
		ProbeController probeController() {
			return new ProbeController();
		}

	}

	@RestController
	static class ProbeController {

		@GetMapping("/api/probe")
		Map<String, String> probe() {
			return Map.of("status", "ok");
		}

		@PostMapping("/api/probe/echo")
		ProbePayload echo(@RequestBody ProbePayload payload) {
			return payload;
		}

		@GetMapping("/api/probe/session")
		Map<String, String> session(DeviceSession deviceSession) {
			return Map.of("deviceId", deviceSession.deviceId().toString());
		}

	}

	record ProbePayload(String value) {
	}

}
