package com.cloudprojecteam.cloud_project_api.infrastructure;

import com.cloudprojecteam.cloud_project_api.config.KakaoProperties;
import com.cloudprojecteam.cloud_project_api.domain.GeoPoint;
import com.cloudprojecteam.cloud_project_api.domain.WalkRoute;
import com.fasterxml.jackson.annotation.JsonProperty;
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
 * 카카오모빌리티 도보 길찾기 API로 도보 경로를 조회합니다.
 *
 * <p>요청과 응답의 좌표는 경도, 위도 순서를 사용합니다. 응답의 경로 좌표는 구간별 도로마다 경도와 위도가 번갈아
 * 나열된 배열로 전달되므로 순서대로 이어 붙여 하나의 경로로 변환합니다. 소요 시간은 초 단위로 전달되므로 분 단위로
 * 올림 처리합니다.
 *
 * <p>외부 호출이 지연되면 화면 진입이 늦어지므로 연결과 응답 대기 시간을 짧게 제한합니다. 시간 안에 응답하지 않으면
 * 직선 경로로 대체합니다.
 *
 * <p>카카오모빌리티 도보 길찾기 API는 제휴 계약이 필요한 API입니다. REST API 키가 설정되지 않았거나 호출 권한이
 * 없으면 빈 값을 반환하여 직선 경로로 대체합니다.
 */
@Component
public class KakaoWalkRouteFinder implements WalkRouteFinder {

	private static final Logger logger = LoggerFactory.getLogger(KakaoWalkRouteFinder.class);

	private static final String BASE_URL = "https://apis-navi.kakaomobility.com";

	private static final String DIRECTIONS_PATH = "/affiliate/walking/v1/directions";

	private static final Duration TIMEOUT = Duration.ofSeconds(2);

	private static final int SUCCESS = 0;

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
			DirectionsResponse response = this.restClient.get()
					.uri(uri -> uri.path(DIRECTIONS_PATH)
							.queryParam("origin", coordinate(origin))
							.queryParam("destination", coordinate(destination))
							.build())
					.header(HttpHeaders.AUTHORIZATION, "KakaoAK " + this.restApiKey)
					.retrieve()
					.body(DirectionsResponse.class);
			return toRoute(response);
		}
		catch (RestClientException exception) {
			logger.warn("Kakao walking directions request failed", exception);
			return Optional.empty();
		}
	}

	static Optional<WalkRoute> toRoute(DirectionsResponse response) {
		if (response == null || response.routes() == null || response.routes().isEmpty()) {
			return Optional.empty();
		}
		Route route = response.routes().getFirst();
		if (route.resultCode() != SUCCESS || route.summary() == null || route.sections() == null) {
			return Optional.empty();
		}
		List<GeoPoint> path = new ArrayList<>();
		for (Section section : route.sections()) {
			for (Road road : section.roads()) {
				for (int index = 0; index + 1 < road.vertexes().size(); index += 2) {
					path.add(new GeoPoint(road.vertexes().get(index + 1), road.vertexes().get(index)));
				}
			}
		}
		if (path.size() < 2) {
			return Optional.empty();
		}
		int walkMinutes = (int) Math.ceil((double) route.summary().duration() / SECONDS_PER_MINUTE);
		return Optional.of(new WalkRoute(route.summary().distance(), walkMinutes, path, false));
	}

	private String coordinate(GeoPoint point) {
		return point.lng() + "," + point.lat();
	}

	record DirectionsResponse(List<Route> routes) {
	}

	record Route(@JsonProperty("result_code") int resultCode, Summary summary, List<Section> sections) {
	}

	record Summary(int distance, int duration) {
	}

	record Section(List<Road> roads) {
	}

	record Road(List<Double> vertexes) {
	}

}
