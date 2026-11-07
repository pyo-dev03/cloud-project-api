package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.domain.AlternativeType;
import com.cloudprojecteam.cloud_project_api.domain.Purpose;
import com.cloudprojecteam.cloud_project_api.domain.Requirement;
import com.cloudprojecteam.cloud_project_api.domain.SortKey;
import com.cloudprojecteam.cloud_project_api.service.SpaceSearchResult;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * 검색 결과가 없을 때 제공하는 대안입니다.
 *
 * <p>제거한 필요 조건과 변경한 인원은 대안 유형에 해당할 때만 포함합니다. API 명세에서 두 필드를 빈 값으로 정의하지
 * 않고 유형별로 포함 여부를 구분하므로, 해당하지 않는 필드는 응답에서 생략합니다.
 *
 * <p>재검색 쿼리에는 최초 검색에 적용한 기준 시각을 그대로 포함합니다. 대안의 후보 수와 재검색 결과가 서로 다른
 * 기준 시각으로 계산되지 않도록 하기 위한 처리입니다.
 */
public record AlternativeInfo(AlternativeType type,
		@JsonInclude(JsonInclude.Include.NON_NULL) Requirement requirement,
		@JsonInclude(JsonInclude.Include.NON_NULL) Integer headcount, int count, Query query) {

	public record Query(String origin, Purpose purpose, int headcount, List<Requirement> require, List<SortKey> sort,
			OffsetDateTime searchedAt) {
	}

	public static AlternativeInfo of(SpaceSearchResult.Alternative alternative, String origin,
			OffsetDateTime searchedAt) {
		var condition = alternative.condition();
		return new AlternativeInfo(alternative.type(), alternative.requirement(), alternative.headcount(),
				alternative.count(), new Query(origin, condition.purpose(), condition.headcount(),
						condition.requirements(), condition.sortKeys(), searchedAt));
	}

}
