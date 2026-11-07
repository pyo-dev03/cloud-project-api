package com.cloudprojecteam.cloud_project_api.service;

import com.cloudprojecteam.cloud_project_api.domain.AlternativeType;
import com.cloudprojecteam.cloud_project_api.domain.Requirement;
import com.cloudprojecteam.cloud_project_api.domain.SearchCondition;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * 공간 검색 결과입니다. 후보가 있으면 대안은 빈 목록이고, 후보가 없을 때만 대안을 포함합니다.
 */
public record SpaceSearchResult(OffsetDateTime searchedAt, List<Candidate> candidates,
		List<Alternative> alternatives) {

	public record Candidate(int rank, int distanceMeters, int walkMinutes, SpaceView space) {
	}

	/**
	 * 검색 조건을 완화한 대안입니다. 제거한 필요 조건은 조건 제거 대안에만, 변경한 인원은 인원 감소 대안에만
	 * 포함합니다.
	 */
	public record Alternative(AlternativeType type, Requirement requirement, Integer headcount, int count,
			SearchCondition condition) {
	}

}
