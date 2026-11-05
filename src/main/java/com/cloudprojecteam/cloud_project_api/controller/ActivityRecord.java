package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.domain.SpaceHistory;
import java.time.OffsetDateTime;

public record ActivityRecord(OffsetDateTime at, AdminInfo by) {

	public static ActivityRecord from(SpaceHistory.Entry entry) {
		if (entry == null) {
			return null;
		}
		return new ActivityRecord(entry.at(), new AdminInfo(entry.adminName(), entry.adminEmail()));
	}

}
