package com.cloudprojecteam.cloud_project_api.domain;

/**
 * 위도와 경도로 나타낸 지점입니다.
 *
 * <p>두 지점 사이의 거리는 하버사인 공식으로 계산한 직선거리이며, 미터 단위 정수로 반올림합니다. 실제 도보 경로가
 * 아니므로 공간 검색의 거리와 예상 도보 시간에만 사용합니다.
 */
public record GeoPoint(double lat, double lng) {

	private static final double EARTH_RADIUS_METERS = 6_371_000;

	private static final double WALK_METERS_PER_MINUTE = 70;

	public int distanceMetersTo(GeoPoint other) {
		double latDelta = Math.toRadians(other.lat - this.lat);
		double lngDelta = Math.toRadians(other.lng - this.lng);
		double haversine = Math.pow(Math.sin(latDelta / 2), 2) + Math.cos(Math.toRadians(this.lat))
				* Math.cos(Math.toRadians(other.lat)) * Math.pow(Math.sin(lngDelta / 2), 2);
		return (int) Math.round(2 * EARTH_RADIUS_METERS * Math.asin(Math.sqrt(haversine)));
	}

	/**
	 * 분속 70m를 기준으로 예상 도보 시간을 계산합니다. 1분 미만의 나머지는 올림 처리합니다.
	 */
	public static int walkMinutes(int distanceMeters) {
		return (int) Math.ceil(distanceMeters / WALK_METERS_PER_MINUTE);
	}

}
