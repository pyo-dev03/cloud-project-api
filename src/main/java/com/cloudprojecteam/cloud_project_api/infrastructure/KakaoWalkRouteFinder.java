package com.cloudprojecteam.cloud_project_api.infrastructure;

import com.cloudprojecteam.cloud_project_api.config.KakaoProperties;
import com.cloudprojecteam.cloud_project_api.domain.GeoPoint;
import com.cloudprojecteam.cloud_project_api.domain.WalkRoute;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * 카카오맵 도보 경로 조회 API로 도보 경로를 조회합니다.
 *
 * <p>요청과 응답의 좌표는 경도(x), 위도(y) 순서를 사용합니다. 응답의 경로 좌표는 안내 단계마다 나뉘어 전달되므로
 * 순서대로 이어 붙여 하나의 경로로 변환하고, 단계 경계에서 겹치는 좌표는 한 번만 남깁니다. 소요 시간은 초 단위로
 * 전달되므로 분 단위로 올림 처리합니다.
 *
 * <p>외부 호출이 지연되면 화면 진입이 늦어지므로 연결과 응답 대기 시간을 짧게 제한합니다. 시간 안에 응답하지 않으면
 * 직선 경로로 대체합니다.
 *
 * <p>REST API 키가 설정되지 않았거나, 호출에 실패했거나, 응답 상태가 성공이 아니거나, 응답 좌표 형식이 예상과
 * 다르면 빈 값을 반환하여 직선 경로로 대체합니다. 외부 응답 형식 문제로 사용자 요청이 실패하지 않도록 하기
 * 위함입니다.
 */
@Component
public class KakaoWalkRouteFinder implements WalkRouteFinder {

	private static final Logger logger = LoggerFactory.getLogger(KakaoWalkRouteFinder.class);

	private static final String BASE_URL = "https://dapi.kakao.com";

	private static final String WALK_PATH = "/v2/routing/walk";

	private static final Duration TIMEOUT = Duration.ofSeconds(2);

	private static final String SUCCESS = "OK";

	private static final int SECONDS_PER_MINUTE = 60;

	private final RestClient restClient;

	private final String restApiKey;

	KakaoWalkRouteFinder(KakaoProperties kakaoProperties) {
		JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(
				HttpClient.newBuilder().connectTimeout(TIMEOUT).build());
		requestFactory.setReadTimeout(TIMEOUT);
		this.restClient = RestClient.builder().baseUrl(BASE_URL).requestFactory(requestFactory).build();
		this.restApiKey = kakaoProperties.restApiKey();
	}

	@Override
	public Optional<WalkRoute> find(GeoPoint origin, GeoPoint destination) {
		if (!StringUtils.hasText(this.restApiKey)) {
			return Optional.empty();
		}
		try {
			WalkResponse response = this.restClient.get()
					.uri(uri -> uri.path(WALK_PATH)
							.queryParam("start_x", origin.lng())
							.queryParam("start_y", origin.lat())
							.queryParam("end_x", destination.lng())
							.queryParam("end_y", destination.lat())
							.build())
					.header(HttpHeaders.AUTHORIZATION, "KakaoAK " + this.restApiKey)
					.retrieve()
					.body(WalkResponse.class);
			return toRoute(response);
		}
		catch (RestClientException exception) {
			logger.warn("Kakao walk route request failed", exception);
			return Optional.empty();
		}
		catch (RuntimeException exception) {
			logger.warn("Kakao walk route response could not be converted", exception);
			return Optional.empty();
		}
	}

	static Optional<WalkRoute> toRoute(WalkResponse response) {
		if (response == null || !SUCCESS.equals(response.status()) || response.route() == null) {
			return Optional.empty();
		}
		Route route = response.route();
		if (route.properties() == null || route.legs() == null) {
			return Optional.empty();
		}
		List<GeoPoint> path = new ArrayList<>();
		for (Leg leg : route.legs()) {
			if (leg.steps() == null) {
				continue;
			}
			for (Step step : leg.steps()) {
				if (step.path() == null || step.path().points() == null) {
					continue;
				}
				for (List<Double> point : step.path().points()) {
					if (point == null || point.size() < 2 || point.get(0) == null || point.get(1) == null) {
						return Optional.empty();
					}
					GeoPoint next = new GeoPoint(point.get(1), point.get(0));
					if (path.isEmpty() || !path.getLast().equals(next)) {
						path.add(next);
					}
				}
			}
		}
		if (path.size() < 2) {
			return Optional.empty();
		}
		int walkMinutes = (int) Math.ceil((double) route.properties().totalTime() / SECONDS_PER_MINUTE);
		return Optional.of(new WalkRoute(route.properties().totalDistance(), walkMinutes, path, false));
	}

	record WalkResponse(String status, Route route) {
	}

	record Route(RouteProperties properties, List<Leg> legs) {
	}

	record RouteProperties(int totalDistance, int totalTime) {
	}

	record Leg(List<Step> steps) {
	}

	record Step(StepPath path) {
	}

	record StepPath(List<List<Double>> points) {
	}

}
