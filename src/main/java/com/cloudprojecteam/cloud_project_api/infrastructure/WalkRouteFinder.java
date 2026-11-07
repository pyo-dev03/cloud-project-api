package com.cloudprojecteam.cloud_project_api.infrastructure;

import com.cloudprojecteam.cloud_project_api.domain.GeoPoint;
import com.cloudprojecteam.cloud_project_api.domain.WalkRoute;
import java.util.Optional;

/**
 * 외부 지도 서비스에서 도보 경로를 조회합니다.
 *
 * <p>외부 호출이 필요하므로 테스트에서 대체할 수 있도록 인터페이스와 구현을 분리합니다.
 *
 * <p>구현체는 외부 호출에 실패하거나 경로를 찾지 못하면 예외 대신 빈 값을 반환합니다. 도보 경로 조회 API는 이
 * 경우에도 에러 없이 직선 경로를 반환해야 하기 때문입니다.
 */
public interface WalkRouteFinder {

	Optional<WalkRoute> find(GeoPoint origin, GeoPoint destination);

}
