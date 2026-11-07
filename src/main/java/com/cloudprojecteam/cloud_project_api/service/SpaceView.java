package com.cloudprojecteam.cloud_project_api.service;

import com.cloudprojecteam.cloud_project_api.domain.Photo;
import com.cloudprojecteam.cloud_project_api.domain.ReinspectionCategory;
import com.cloudprojecteam.cloud_project_api.domain.Review;
import com.cloudprojecteam.cloud_project_api.domain.Space;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * 사용자 화면에 필요한 공간 정보와 사용자 피드백을 함께 담습니다.
 *
 * <p>평균 별점은 후기가 없으면 빈 값입니다. 재조사 결과는 최근 처리 순으로 정렬합니다.
 */
public record SpaceView(Space space, List<Photo> photos, Double ratingAverage, long ratingCount,
		List<Review> recentReviews, List<ResultView> reinspectionResults) {

	public record ResultView(List<ReinspectionCategory> categories, String result, OffsetDateTime resolvedAt) {
	}

}
