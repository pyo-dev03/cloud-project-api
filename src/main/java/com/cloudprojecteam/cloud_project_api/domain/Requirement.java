package com.cloudprojecteam.cloud_project_api.domain;

import java.util.function.Predicate;

/**
 * 공간 검색에서 반드시 충족해야 하는 조건입니다.
 */
public enum Requirement {

	FREE(space -> !space.rules().cafe()),
	TALK(space -> space.rules().talkAllowed()),
	QUIET(space -> space.rules().noiseLevel() == NoiseLevel.QUIET),
	CHARGE(space -> space.facilities().chargeableTables() >= 1),
	WIFI(space -> space.facilities().freeWifi());

	private final Predicate<Space> rule;

	Requirement(Predicate<Space> rule) {
		this.rule = rule;
	}

	public boolean isSatisfiedBy(Space space) {
		return this.rule.test(space);
	}

}
