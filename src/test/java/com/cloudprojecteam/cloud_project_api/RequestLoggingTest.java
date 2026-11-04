package com.cloudprojecteam.cloud_project_api;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 실제 서버를 기동해 요청 로깅과 지표 수집이 정상적으로 동작하는지 검증합니다.
 *
 * <p>다음 다섯 가지 항목을 확인합니다.
 *
 * <ol>
 * <li>접근 로그에 요청 메서드, 요청 경로, 응답 상태 코드, 처리 시간이 기록되는지 확인합니다.
 * <li>{@code /api} 외부 경로의 요청에는 접근 로그가 기록되지 않는지 확인합니다.
 * <li>공통 응답 헤더와 접근 로그가 동일한 요청에 함께 적용되는지 확인합니다.
 * <li>접근 로그와 예외 로그에 동일한 추적 식별자가 포함되는지 확인합니다.
 * <li>지표 조회 엔드포인트에서 요청 수와 응답 시간을 확인할 수 있는지 검증합니다.
 * </ol>
 *
 * <p>로그 출력을 캡처해 검증합니다. 로그는 HTTP 응답에 포함되지 않으므로 응답만으로는 로그 기록 여부와 추적
 * 식별자의 일치 여부를 확인할 수 없습니다.
 */
@ExtendWith(OutputCaptureExtension.class)
@Import({ TestcontainersConfiguration.class, RequestLoggingTest.LogProbeConfiguration.class })
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class RequestLoggingTest {

	private static final HttpClient CLIENT = HttpClient.newHttpClient();

	private static final Pattern TRACE_ID = Pattern.compile("\\[([0-9a-f-]{36})]");

	@LocalServerPort
	private int port;

	@Test
	void accessLogRecordsRequestAndResponse(CapturedOutput output) throws Exception {
		HttpResponse<String> response = get("/api/log-probe");

		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(output).contains("method=GET path=/api/log-probe status=200 durationMs=");
	}

	@Test
	void accessLogIsNotRecordedOutsideApiPaths(CapturedOutput output) throws Exception {
		get("/actuator/health");

		assertThat(output).doesNotContain("path=/actuator/health");
	}

	@Test
	void commonResponseHeadersAreAppliedWithAccessLog(CapturedOutput output) throws Exception {
		HttpResponse<String> response = get("/api/log-probe");

		assertThat(response.headers().firstValue("Cache-Control")).hasValue("no-store");
		assertThat(output).contains("path=/api/log-probe");
	}

	@Test
	void accessLogAndExceptionLogShareTraceId(CapturedOutput output) throws Exception {
		HttpResponse<String> response = get("/api/log-probe/failure");

		assertThat(response.statusCode()).isEqualTo(500);
		String accessLogLine = findLine(output, "path=/api/log-probe/failure");
		String exceptionLogLine = findLine(output, "COMMON_INTERNAL_SERVER_ERROR");
		assertThat(traceIdOf(accessLogLine)).isEqualTo(traceIdOf(exceptionLogLine));
	}

	@Test
	void metricsEndpointExposesRequestCountAndResponseTime() throws Exception {
		get("/api/log-probe");

		HttpResponse<String> response = get("/actuator/metrics/http.server.requests");

		assertThat(response.statusCode()).isEqualTo(200);
		assertThat(response.body()).contains("COUNT").contains("TOTAL_TIME").contains("MAX");
	}

	private String findLine(CapturedOutput output, String keyword) {
		return output.getAll()
				.lines()
				.filter(line -> line.contains(keyword))
				.findFirst()
				.orElseThrow(() -> new AssertionError("log line not found: " + keyword));
	}

	private String traceIdOf(String logLine) {
		Matcher matcher = TRACE_ID.matcher(logLine);
		assertThat(matcher.find()).as("trace id not found in log line: %s", logLine).isTrue();
		return matcher.group(1);
	}

	private HttpResponse<String> get(String path) throws Exception {
		return CLIENT.send(HttpRequest.newBuilder(URI.create("http://localhost:" + this.port + path)).GET().build(),
				HttpResponse.BodyHandlers.ofString());
	}

	@TestConfiguration(proxyBeanMethods = false)
	static class LogProbeConfiguration {

		@Bean
		LogProbeController logProbeController() {
			return new LogProbeController();
		}

	}

	@RestController
	static class LogProbeController {

		@GetMapping("/api/log-probe")
		Map<String, String> probe() {
			return Map.of("status", "ok");
		}

		@GetMapping("/api/log-probe/failure")
		void failure() {
			throw new IllegalStateException("probe failure");
		}

	}

}
