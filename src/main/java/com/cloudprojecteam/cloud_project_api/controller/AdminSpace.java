package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.common.PhotoUrlFactory;
import com.cloudprojecteam.cloud_project_api.domain.Space;
import com.cloudprojecteam.cloud_project_api.service.AdminSpaceDetailView;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * 관리자 API에서 사용하는 공간의 전체 정보를 나타냅니다.
 *
 * <p>API 명세에서 여러 오퍼레이션이 동일한 스키마를 사용하도록 정의하므로 오퍼레이션별로 모델을 분리하지 않고
 * 공통 모델을 사용합니다.
 */
public record AdminSpace(UUID id, boolean isPublic, Location location, SpaceBuilding building, Photos photos,
		Rules rules, Facilities facilities, int chargeableRatio, Impressions impressions, ActivityHistory history,
		List<ReinspectionRequestInfo> pendingReinspections, OffsetDateTime lastResolvedAt) {

	public static AdminSpace of(AdminSpaceDetailView view, PhotoUrlFactory photoUrlFactory) {
		Space space = view.space();
		return new AdminSpace(space.getId(), space.isPublic(), Location.from(space),
				SpaceBuilding.from(space.getBuilding()), Photos.of(view.photos(), photoUrlFactory),
				Rules.from(space), Facilities.from(space), space.chargeableRatio(), Impressions.from(space),
				ActivityHistory.from(view.history()),
				view.pendingReinspections().stream().map(ReinspectionRequestInfo::from).toList(),
				view.history().lastResolvedAt());
	}

}
