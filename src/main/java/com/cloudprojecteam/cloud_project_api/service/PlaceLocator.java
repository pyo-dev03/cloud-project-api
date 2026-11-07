package com.cloudprojecteam.cloud_project_api.service;

import com.cloudprojecteam.cloud_project_api.common.ApiException;
import com.cloudprojecteam.cloud_project_api.common.ErrorCode;
import com.cloudprojecteam.cloud_project_api.domain.GeoPoint;
import com.cloudprojecteam.cloud_project_api.domain.PlaceQuery;
import com.cloudprojecteam.cloud_project_api.infrastructure.BuildingRepository;
import org.springframework.stereotype.Component;

/**
 * 쿼리로 지정한 장소를 좌표로 변환합니다. 건물을 지정하면 건물의 대표 좌표를 사용합니다.
 *
 * <p>지정한 건물이 존재하지 않으면 건물 조회 실패로 처리합니다. 공간 검색과 도보 경로 조회가 같은 규칙을
 * 사용합니다.
 */
@Component
public class PlaceLocator {

	private final BuildingRepository buildingRepository;

	PlaceLocator(BuildingRepository buildingRepository) {
		this.buildingRepository = buildingRepository;
	}

	public GeoPoint locate(PlaceQuery place) {
		return switch (place) {
			case PlaceQuery.CoordinatePlace coordinate -> coordinate.point();
			case PlaceQuery.BuildingPlace building -> this.buildingRepository.findById(building.buildingId())
					.map(found -> new GeoPoint(found.getLat(), found.getLng()))
					.orElseThrow(() -> new ApiException(ErrorCode.BUILDING_NOT_FOUND));
		};
	}

}
