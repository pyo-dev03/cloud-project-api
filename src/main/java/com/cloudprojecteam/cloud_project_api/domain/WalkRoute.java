package com.cloudprojecteam.cloud_project_api.domain;

import java.util.List;

/**
 * 출발점부터 도착점까지의 도보 경로입니다.
 *
 * <p>외부 지도 서비스에서 경로를 찾지 못하면 두 지점을 잇는 직선 경로로 대체합니다. 직선 경로의 예상 도보 시간은
 * 공간 검색과 같은 분속 70m 기준으로 계산합니다.
 */
public record WalkRoute(int distanceMeters, int walkMinutes, List<GeoPoint> path, boolean approximate) {

	public WalkRoute {
		path = List.copyOf(path);
	}

	public static WalkRoute straightLine(GeoPoint origin, GeoPoint destination) {
		int distanceMeters = origin.distanceMetersTo(destination);
		return new WalkRoute(distanceMeters, GeoPoint.walkMinutes(distanceMeters), List.of(origin, destination), true);
	}

}
