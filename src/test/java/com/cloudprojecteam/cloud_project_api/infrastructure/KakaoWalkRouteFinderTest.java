package com.cloudprojecteam.cloud_project_api.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.cloudprojecteam.cloud_project_api.config.KakaoProperties;
import com.cloudprojecteam.cloud_project_api.domain.GeoPoint;
import com.cloudprojecteam.cloud_project_api.domain.WalkRoute;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class KakaoWalkRouteFinderTest {

	private static final JsonMapper JSON = JsonMapper.builder().build();

	@Test
	void responseIsConvertedToRouteInLatitudeLongitudeOrder() {
		KakaoWalkRouteFinder.DirectionsResponse response = JSON.readValue("""
				{
				  "trans_id": "test",
				  "routes": [{
				    "result_code": 0,
				    "result_message": "길찾기 성공",
				    "summary": { "distance": 450, "duration": 361 },
				    "sections": [{
				      "distance": 450, "duration": 361,
				      "roads": [
				        { "distance": 200, "duration": 160, "vertexes": [127.0803, 37.2467, 127.0809, 37.2459] },
				        { "distance": 250, "duration": 201, "vertexes": [127.0817, 37.2441] }
				      ]
				    }]
				  }]
				}
				""", KakaoWalkRouteFinder.DirectionsResponse.class);

		WalkRoute route = KakaoWalkRouteFinder.toRoute(response).orElseThrow();

		assertThat(route.distanceMeters()).isEqualTo(450);
		assertThat(route.walkMinutes()).isEqualTo(7);
		assertThat(route.approximate()).isFalse();
		assertThat(route.path()).containsExactly(new GeoPoint(37.2467, 127.0803), new GeoPoint(37.2459, 127.0809),
				new GeoPoint(37.2441, 127.0817));
	}

	@Test
	void failedSearchIsTreatedAsMissingRoute() {
		KakaoWalkRouteFinder.DirectionsResponse response = JSON.readValue("""
				{ "routes": [{ "result_code": 104, "result_message": "출발지와 도착지가 너무 가까움" }] }
				""", KakaoWalkRouteFinder.DirectionsResponse.class);

		assertThat(KakaoWalkRouteFinder.toRoute(response)).isEmpty();
	}

	@Test
	void missingKeySkipsExternalCall() {
		KakaoWalkRouteFinder finder = new KakaoWalkRouteFinder(new KakaoProperties(""));

		assertThat(finder.find(new GeoPoint(37.2467, 127.0803), new GeoPoint(37.2441, 127.0817))).isEmpty();
	}

}
