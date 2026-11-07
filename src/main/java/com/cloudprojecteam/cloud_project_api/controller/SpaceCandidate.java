package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.common.PhotoUrlFactory;
import com.cloudprojecteam.cloud_project_api.service.SpaceSearchResult;
import com.fasterxml.jackson.annotation.JsonUnwrapped;

/**
 * 공간 검색 후보입니다. 사용자용 공간 정보에 순위, 직선거리, 예상 도보 시간을 추가한 구조입니다.
 *
 * <p>API 명세에서 후보 필드를 공간 정보와 같은 단계에 두므로 공간 정보를 펼쳐서 직렬화합니다.
 */
public record SpaceCandidate(int rank, int distanceM, int walkMin, @JsonUnwrapped SpaceInfo space) {

	public static SpaceCandidate of(SpaceSearchResult.Candidate candidate, PhotoUrlFactory photoUrlFactory) {
		return new SpaceCandidate(candidate.rank(), candidate.distanceMeters(), candidate.walkMinutes(),
				SpaceInfo.of(candidate.space(), photoUrlFactory));
	}

}
