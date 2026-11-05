package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.domain.SpaceHistory;

public record ActivityHistory(ActivityRecord firstSurvey, ActivityRecord lastModified) {

	public static ActivityHistory from(SpaceHistory history) {
		return new ActivityHistory(ActivityRecord.from(history.firstSurvey()),
				ActivityRecord.from(history.lastModified()));
	}

}
