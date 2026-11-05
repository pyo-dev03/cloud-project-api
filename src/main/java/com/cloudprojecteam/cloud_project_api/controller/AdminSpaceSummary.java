package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.service.AdminSpaceSummaryView;
import java.time.OffsetDateTime;
import java.util.UUID;

public record AdminSpaceSummary(UUID id, String name, BuildingSummary building, boolean isPublic,
		OffsetDateTime lastModifiedAt, boolean stale, long pendingReinspectionCount) {

	public static AdminSpaceSummary from(AdminSpaceSummaryView view) {
		return new AdminSpaceSummary(view.id(), view.name(),
				new BuildingSummary(view.buildingId(), view.buildingName()), view.isPublic(), view.lastModifiedAt(),
				view.stale(), view.pendingReinspectionCount());
	}

}
