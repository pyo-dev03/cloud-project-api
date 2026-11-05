package com.cloudprojecteam.cloud_project_api.domain;

import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * 작업 이력을 기준으로 화면에 표시할 세 가지 시각을 계산합니다.
 *
 * <p>최초 조사 시각은 공간 생성 기록을 기준으로 합니다. 최근 수정 시각은 공개 상태 변경을 제외한 가장 최근 작업
 * 시각이며, 마지막 처리 시각은 가장 최근 재조사 처리 기록을 기준으로 합니다.
 *
 * <p>계산 규칙을 한곳에서 관리하여 데이터베이스 없이도 단위 테스트로 검증할 수 있도록 합니다.
 */
public record SpaceHistory(Entry firstSurvey, Entry lastModified, OffsetDateTime lastResolvedAt) {

	public record Entry(OffsetDateTime at, String adminEmail, String adminName) {

		private static Entry from(SpaceActivity activity) {
			return new Entry(activity.getOccurredAt(), activity.getAdminEmail(), activity.getAdminName());
		}

	}

	public static SpaceHistory from(List<SpaceActivity> activities) {
		Set<SpaceActivityType> excluded = SpaceActivityType.excludedFromLastModified();
		Entry firstSurvey = activities.stream()
				.filter(activity -> activity.getType() == SpaceActivityType.FIRST_SURVEY)
				.min(Comparator.comparing(SpaceActivity::getOccurredAt))
				.map(Entry::from)
				.orElse(null);
		Entry lastModified = activities.stream()
				.filter(activity -> !excluded.contains(activity.getType()))
				.max(Comparator.comparing(SpaceActivity::getOccurredAt))
				.map(Entry::from)
				.orElse(null);
		OffsetDateTime lastResolvedAt = activities.stream()
				.filter(activity -> activity.getType() == SpaceActivityType.REINSPECTION_RESOLVE)
				.map(SpaceActivity::getOccurredAt)
				.max(Comparator.naturalOrder())
				.orElse(null);
		return new SpaceHistory(firstSurvey, lastModified, lastResolvedAt);
	}

}
