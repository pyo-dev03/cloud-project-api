package com.cloudprojecteam.cloud_project_api.domain;

import java.util.UUID;

/**
 * 쿼리 문자열로 지정한 장소입니다. 건물은 {@code building:{id}}, 좌표는 {@code geo:{lat},{lng}} 형식으로 전달합니다.
 *
 * <p>형식 검증은 요청 파라미터에서 처리하므로 이 타입은 검증을 통과한 값만 해석합니다.
 */
public sealed interface PlaceQuery {

	String PATTERN = "^(building:[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"
			+ "|geo:-?[0-9]{1,3}(\\.[0-9]+)?,-?[0-9]{1,3}(\\.[0-9]+)?)$";

	String PATTERN_MESSAGE = "must match building:{uuid} or geo:{lat},{lng}";

	record BuildingPlace(UUID buildingId) implements PlaceQuery {
	}

	record CoordinatePlace(GeoPoint point) implements PlaceQuery {
	}

	static PlaceQuery parse(String value) {
		if (value.startsWith("building:")) {
			return new BuildingPlace(UUID.fromString(value.substring("building:".length())));
		}
		String[] coordinates = value.substring("geo:".length()).split(",");
		return new CoordinatePlace(
				new GeoPoint(Double.parseDouble(coordinates[0]), Double.parseDouble(coordinates[1])));
	}

}
