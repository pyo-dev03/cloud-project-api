package com.cloudprojecteam.cloud_project_api.domain;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

/**
 * 공간 검색 조건과 조건을 충족하는지 판단하는 규칙을 관리합니다.
 *
 * <p>이용 시간은 검색 기준 시각에 예상 도보 시간을 더한 도착 시각을 기준으로 판단합니다. 도착 시각이 운영 시작
 * 시각 이후이고 마감 1시간 전 이전이어야 합니다. 24시간 운영하는 공간은 시간 조건을 항상 충족합니다.
 *
 * <p>도착 시각은 한국 표준시로 변환한 뒤 판단합니다. 공간의 이용 시간이 한국 표준시 기준으로 저장되어 있기
 * 때문입니다.
 */
public record SearchCondition(Purpose purpose, int headcount, List<Requirement> requirements,
		List<SortKey> sortKeys) {

	private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");

	private static final int MINUTES_PER_DAY = 1440;

	private static final int LAST_ARRIVAL_BEFORE_CLOSE_MINUTES = 60;

	public SearchCondition {
		requirements = List.copyOf(requirements);
		sortKeys = List.copyOf(sortKeys);
	}

	public boolean matches(Space space, int walkMinutes, OffsetDateTime searchedAt) {
		return space.location().purposes().contains(this.purpose)
				&& space.facilities().maxSeatsPerTable() >= this.headcount
				&& isOpenOnArrival(space.rules(), searchedAt.plusMinutes(walkMinutes))
				&& this.requirements.stream().allMatch(requirement -> requirement.isSatisfiedBy(space));
	}

	public double score(Space space, int distanceMeters) {
		return this.sortKeys.stream()
				.mapToDouble(sortKey -> sortKey.score(space, distanceMeters))
				.average()
				.orElse(0);
	}

	public SearchCondition withoutRequirement(Requirement requirement) {
		return new SearchCondition(this.purpose, this.headcount,
				this.requirements.stream().filter(other -> other != requirement).toList(), this.sortKeys);
	}

	public SearchCondition withHeadcount(int headcount) {
		return new SearchCondition(this.purpose, headcount, this.requirements, this.sortKeys);
	}

	public SearchCondition withoutRequirements() {
		return new SearchCondition(this.purpose, this.headcount, List.of(), this.sortKeys);
	}

	private boolean isOpenOnArrival(SpaceRules rules, OffsetDateTime arrival) {
		if (rules.openMinuteOfDay() == 0 && rules.closeMinuteOfDay() == MINUTES_PER_DAY) {
			return true;
		}
		ZonedDateTime koreanArrival = arrival.atZoneSameInstant(KOREA);
		int arrivalMinute = koreanArrival.getHour() * 60 + koreanArrival.getMinute();
		return rules.openMinuteOfDay() <= arrivalMinute
				&& arrivalMinute <= rules.closeMinuteOfDay() - LAST_ARRIVAL_BEFORE_CLOSE_MINUTES;
	}

}
