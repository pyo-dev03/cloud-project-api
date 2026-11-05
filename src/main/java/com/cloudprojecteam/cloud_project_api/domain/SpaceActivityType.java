package com.cloudprojecteam.cloud_project_api.domain;

import java.util.Set;

/**
 * 공간 작업의 종류를 정의합니다.
 *
 * <p>최근 수정 시각을 계산할 때 공개 상태 변경 작업은 제외합니다. 제외 대상 작업 종류를 이 열거값에서 관리하여
 * 목록 조회 쿼리와 상세 조회 계산에서 동일한 기준을 사용하도록 합니다.
 */
public enum SpaceActivityType {

	FIRST_SURVEY, SECTION_UPDATE, REINSPECTION_RESOLVE, VISIBILITY_CHANGE;

	public static Set<SpaceActivityType> excludedFromLastModified() {
		return Set.of(VISIBILITY_CHANGE);
	}

}
