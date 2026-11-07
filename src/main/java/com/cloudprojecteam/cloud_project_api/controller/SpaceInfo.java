package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.common.PhotoUrlFactory;
import com.cloudprojecteam.cloud_project_api.domain.Space;
import com.cloudprojecteam.cloud_project_api.service.SpaceView;
import java.util.List;
import java.util.UUID;

/**
 * 사용자 API에서 사용하는 공간 정보입니다. 관리자용 공간 정보와 공통 섹션은 같고, 공개 여부와 작업 이력 대신
 * 사용자 피드백을 포함합니다.
 *
 * <p>공간 조회와 공간 검색 후보가 같은 모델을 사용합니다.
 */
public record SpaceInfo(UUID id, Location location, SpaceBuilding building, Photos photos, Rules rules,
		Facilities facilities, int chargeableRatio, Impressions impressions, RatingSummary ratingSummary,
		List<ReviewInfo> recentReviews, List<ReinspectionResultInfo> reinspectionResults) {

	public record RatingSummary(Double avg, long count) {
	}

	public static SpaceInfo of(SpaceView view, PhotoUrlFactory photoUrlFactory) {
		Space space = view.space();
		return new SpaceInfo(space.getId(), Location.from(space), SpaceBuilding.from(space.getBuilding()),
				Photos.of(view.photos(), photoUrlFactory), Rules.from(space), Facilities.from(space),
				space.chargeableRatio(), Impressions.from(space),
				new RatingSummary(view.ratingAverage(), view.ratingCount()),
				view.recentReviews().stream().map(ReviewInfo::from).toList(),
				view.reinspectionResults().stream().map(ReinspectionResultInfo::from).toList());
	}

}
