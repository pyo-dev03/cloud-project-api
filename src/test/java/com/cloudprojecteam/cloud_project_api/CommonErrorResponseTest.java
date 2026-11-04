package com.cloudprojecteam.cloud_project_api;

import static org.assertj.core.api.Assertions.assertThat;

import com.cloudprojecteam.cloud_project_api.common.ApiException;
import com.cloudprojecteam.cloud_project_api.common.ErrorCode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 실제 서버를 기동해 공통 에러 응답이 API 명세와 일치하는지 검증합니다.
 *
 * <p>예외 상황별 에러 코드와 HTTP 상태 코드를 확인합니다. 입력값 검증 실패 시 필드별 상세 정보가 반환되는지
 * 검증하고, 요청 본문 읽기 실패, 본문 크기 초과, 미지원 미디어 타입, 경로 식별자 형식 오류, 요청 횟수 제한 초과,
 * 외부 의존 서비스 장애, 예상하지 못한 서버 오류, 도메인 에러를 각각 재현합니다.
 *
 * <p>재시도 안내가 필요한 에러 응답에는 해당 헤더가 포함되는지 확인합니다. 서버 내부 오류 응답에 예외 메시지가
 * 노출되지 않는지도 검증합니다.
 *
 * <p>검증 실패 사유가 요청 로케일과 관계없이 영어로 반환되는지도 확인합니다. 로케일 설정이 누락되면 번역된 메시지가
 * 반환될 수 있으므로 이를 방지하기 위한 검증을 포함합니다.
 */
@Import({ TestcontainersConfiguration.class, CommonErrorResponseTest.ErrorProbeConfiguration.class })
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CommonErrorResponseTest {

	private static final HttpClient CLIENT = HttpClient.newHttpClient();

	@LocalServerPort
	private int port;

	@Test
	void requestBodyValidationFailureReportsInvalidFields() throws Exception {
		HttpResponse<String> response = post("/api/error-probe/body", "{\"name\":\" \",\"headcount\":20}");

		assertThat(response.statusCode()).isEqualTo(400);
		assertThat(response.body()).contains("COMMON_VALIDATION_FAILED")
				.contains("\"field\":\"headcount\"")
				.contains("must be less than or equal to 10");
	}

	@Test
	void validationReasonStaysInEnglishForKoreanClients() throws Exception {
		HttpResponse<String> response = CLIENT.send(HttpRequest.newBuilder(uri("/api/error-probe/body"))
				.header("Content-Type", "application/json")
				.header("Accept-Language", "ko-KR")
				.POST(HttpRequest.BodyPublishers.ofString("{\"name\":\"study\",\"headcount\":20}"))
				.build(), HttpResponse.BodyHandlers.ofString());

		assertThat(response.body()).contains("must be less than or equal to 10");
	}

	@Test
	void unreadableRequestBodyReturnsBadRequest() throws Exception {
		HttpResponse<String> response = post("/api/error-probe/body", "{\"name\":");

		assertThat(response.statusCode()).isEqualTo(400);
		assertThat(response.body()).contains("COMMON_BAD_REQUEST");
	}

	@Test
	void oversizedRequestBodyReturnsPayloadTooLarge() throws Exception {
		String oversized = "{\"name\":\"" + "a".repeat(1_100_000) + "\",\"headcount\":2}";

		HttpResponse<String> response = post("/api/error-probe/body", oversized);

		assertThat(response.statusCode()).isEqualTo(413);
		assertThat(response.body()).contains("COMMON_PAYLOAD_TOO_LARGE");
	}

	@Test
	void unsupportedContentTypeReturnsUnsupportedMediaType() throws Exception {
		HttpResponse<String> response = CLIENT.send(HttpRequest.newBuilder(uri("/api/error-probe/body"))
				.header("Content-Type", "text/plain")
				.POST(HttpRequest.BodyPublishers.ofString("plain"))
				.build(), HttpResponse.BodyHandlers.ofString());

		assertThat(response.statusCode()).isEqualTo(415);
		assertThat(response.body()).contains("COMMON_UNSUPPORTED_MEDIA_TYPE");
	}

	@Test
	void malformedPathIdentifierReportsInvalidField() throws Exception {
		HttpResponse<String> response = get("/api/error-probe/spaces/not-a-uuid");

		assertThat(response.statusCode()).isEqualTo(400);
		assertThat(response.body()).contains("COMMON_VALIDATION_FAILED")
				.contains("\"field\":\"spaceId\"")
				.contains("must be a valid UUID");
	}

	@Test
	void unsupportedApiVersionReturnsCommonErrorResponse() throws Exception {
		HttpResponse<String> response = CLIENT.send(
				HttpRequest.newBuilder(uri("/api/error-probe/spaces/" + UUID.randomUUID()))
						.header("API-Version", "3")
						.GET()
						.build(),
				HttpResponse.BodyHandlers.ofString());

		assertThat(response.statusCode()).isEqualTo(400);
		assertThat(response.body()).contains("COMMON_INVALID_API_VERSION");
	}

	@Test
	void rateLimitedResponseCarriesRetryAfter() throws Exception {
		HttpResponse<String> response = get("/api/error-probe/rate-limited");

		assertThat(response.statusCode()).isEqualTo(429);
		assertThat(response.body()).contains("COMMON_RATE_LIMITED");
		assertThat(response.headers().firstValue("Retry-After")).hasValue("30");
	}

	@Test
	void dataAccessFailureReturnsServiceUnavailableWithRetryAfter() throws Exception {
		HttpResponse<String> response = get("/api/error-probe/data-access-failure");

		assertThat(response.statusCode()).isEqualTo(503);
		assertThat(response.body()).contains("COMMON_SERVICE_UNAVAILABLE");
		assertThat(response.headers().firstValue("Retry-After")).hasValue("60");
	}

	@Test
	void unexpectedExceptionReturnsInternalServerErrorWithoutInternalDetails() throws Exception {
		HttpResponse<String> response = get("/api/error-probe/unexpected");

		assertThat(response.statusCode()).isEqualTo(500);
		assertThat(response.body()).contains("COMMON_INTERNAL_SERVER_ERROR")
				.contains("서버 내부 오류가 발생했습니다.")
				.doesNotContain("probe failure");
	}

	@Test
	void domainExceptionUsesCodeDefinedStatusAndOmitsDetails() throws Exception {
		HttpResponse<String> response = get("/api/error-probe/space-not-found");

		assertThat(response.statusCode()).isEqualTo(404);
		assertThat(response.body()).contains("SPACE_NOT_FOUND").doesNotContain("details");
	}

	private HttpResponse<String> get(String path) throws Exception {
		return CLIENT.send(HttpRequest.newBuilder(uri(path)).GET().build(), HttpResponse.BodyHandlers.ofString());
	}

	private HttpResponse<String> post(String path, String body) throws Exception {
		return CLIENT.send(HttpRequest.newBuilder(uri(path))
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(body))
				.build(), HttpResponse.BodyHandlers.ofString());
	}

	private URI uri(String path) {
		return URI.create("http://localhost:" + this.port + path);
	}

	@TestConfiguration(proxyBeanMethods = false)
	static class ErrorProbeConfiguration {

		@Bean
		ErrorProbeController errorProbeController() {
			return new ErrorProbeController();
		}

	}

	@RestController
	static class ErrorProbeController {

		@PostMapping("/api/error-probe/body")
		ProbeRequest body(@Valid @RequestBody ProbeRequest request) {
			return request;
		}

		@GetMapping("/api/error-probe/spaces/{spaceId}")
		Map<String, String> space(@PathVariable UUID spaceId) {
			return Map.of("spaceId", spaceId.toString());
		}

		@GetMapping("/api/error-probe/rate-limited")
		void rateLimited() {
			throw new ApiException(ErrorCode.COMMON_RATE_LIMITED, Duration.ofSeconds(30));
		}

		@GetMapping("/api/error-probe/data-access-failure")
		void dataAccessFailure() {
			throw new DataAccessResourceFailureException("probe failure");
		}

		@GetMapping("/api/error-probe/unexpected")
		void unexpected() {
			throw new IllegalStateException("probe failure");
		}

		@GetMapping("/api/error-probe/space-not-found")
		void spaceNotFound() {
			throw new ApiException(ErrorCode.SPACE_NOT_FOUND);
		}

	}

	record ProbeRequest(@NotBlank String name, @Min(1) @Max(10) int headcount) {
	}

}
