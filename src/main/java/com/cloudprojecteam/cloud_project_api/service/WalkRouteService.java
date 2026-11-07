package com.cloudprojecteam.cloud_project_api.service;

import com.cloudprojecteam.cloud_project_api.domain.GeoPoint;
import com.cloudprojecteam.cloud_project_api.domain.PlaceQuery;
import com.cloudprojecteam.cloud_project_api.domain.WalkRoute;
import com.cloudprojecteam.cloud_project_api.infrastructure.WalkRouteFinder;
import org.springframework.stereotype.Service;

/**
 * 출발점부터 도착점까지의 도보 경로를 조회합니다.
 *
 * <p>외부 지도 서비스에서 경로를 찾지 못하면 에러 대신 직선 경로를 반환합니다. 화면에서 경로 표시를 유지해야
 * 하므로 외부 서비스 장애를 사용자 에러로 전달하지 않습니다.
 *
 * <p>외부 호출을 기다리는 동안 데이터베이스 커넥션을 점유하지 않도록 서비스 전체를 트랜잭션으로 묶지 않습니다. 건물
 * 좌표 조회는 저장소의 기본 트랜잭션 안에서 끝납니다.
 */
@Service
public class WalkRouteService {

	private final PlaceLocator placeLocator;

	private final WalkRouteFinder walkRouteFinder;

	WalkRouteService(PlaceLocator placeLocator, WalkRouteFinder walkRouteFinder) {
		this.placeLocator = placeLocator;
		this.walkRouteFinder = walkRouteFinder;
	}

	public WalkRoute find(PlaceQuery origin, PlaceQuery destination) {
		GeoPoint originPoint = this.placeLocator.locate(origin);
		GeoPoint destinationPoint = this.placeLocator.locate(destination);
		return this.walkRouteFinder.find(originPoint, destinationPoint)
				.orElseGet(() -> WalkRoute.straightLine(originPoint, destinationPoint));
	}

}
