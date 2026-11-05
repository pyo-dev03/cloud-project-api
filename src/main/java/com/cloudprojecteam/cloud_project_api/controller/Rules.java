package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.domain.MinuteOfDay;
import com.cloudprojecteam.cloud_project_api.domain.NoiseLevel;
import com.cloudprojecteam.cloud_project_api.domain.Space;

public record Rules(boolean isCafe, boolean talkAllowed, Hours hours, NoiseLevel noiseLevel) {

	public record Hours(String open, String close) {
	}

	public static Rules from(Space space) {
		return new Rules(space.rules().cafe(), space.rules().talkAllowed(),
				new Hours(MinuteOfDay.format(space.rules().openMinuteOfDay()),
						MinuteOfDay.format(space.rules().closeMinuteOfDay())),
				space.rules().noiseLevel());
	}

}
