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
		KakaoWalkRouteFinder.WalkResponse response = JSON.readValue("""
				{
				  "status": "OK",
				  "route": {
				    "properties": { "totalDistance": 450, "totalTime": 361, "landingUrl": "https://map.kakao.com" },
				    "legs": [{
				      "properties": { "distance": 450, "time": 361 },
				      "steps": [
				        {
				          "properties": { "distance": 200, "time": 160, "guidance": "직진", "x": 127.0803, "y": 37.2467 },
				          "path": { "points": [[127.0803, 37.2467], [127.0809, 37.2459]] }
				        },
				        {
				          "properties": { "distance": 250, "time": 201, "guidance": "좌회전", "x": 127.0809, "y": 37.2459 },
				          "path": { "points": [[127.0809, 37.2459], [127.0817, 37.2441]] }
				        }
				      ]
				    }]
				  }
				}
				""", KakaoWalkRouteFinder.WalkResponse.class);

		WalkRoute route = KakaoWalkRouteFinder.toRoute(response).orElseThrow();

		assertThat(route.distanceMeters()).isEqualTo(450);
		assertThat(route.walkMinutes()).isEqualTo(7);
		assertThat(route.approximate()).isFalse();
		assertThat(route.path()).containsExactly(new GeoPoint(37.2467, 127.0803), new GeoPoint(37.2459, 127.0809),
				new GeoPoint(37.2441, 127.0817));
	}

	@Test
	void failedSearchIsTreatedAsMissingRoute() {
		KakaoWalkRouteFinder.WalkResponse response = JSON.readValue("""
				{ "status": "ROUTE_RESULT_NOT_FOUND" }
				""", KakaoWalkRouteFinder.WalkResponse.class);

		assertThat(KakaoWalkRouteFinder.toRoute(response)).isEmpty();
	}

	@Test
	void malformedPointIsTreatedAsMissingRoute() {
		KakaoWalkRouteFinder.WalkResponse response = JSON.readValue("""
				{
				  "status": "OK",
				  "route": {
				    "properties": { "totalDistance": 450, "totalTime": 361 },
				    "legs": [{ "steps": [{ "path": { "points": [[127.0803, 37.2467], [127.0809]] } }] }]
				  }
				}
				""", KakaoWalkRouteFinder.WalkResponse.class);

		assertThat(KakaoWalkRouteFinder.toRoute(response)).isEmpty();
	}

	@Test
	void missingKeySkipsExternalCall() {
		KakaoWalkRouteFinder finder = new KakaoWalkRouteFinder(new KakaoProperties(""));

		assertThat(finder.find(new GeoPoint(37.2467, 127.0803), new GeoPoint(37.2441, 127.0817))).isEmpty();
	}

}
