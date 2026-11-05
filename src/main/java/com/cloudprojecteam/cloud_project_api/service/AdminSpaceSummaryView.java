package com.cloudprojecteam.cloud_project_api.service;

import java.time.OffsetDateTime;
import java.util.UUID;

public record AdminSpaceSummaryView(UUID id, String name, UUID buildingId, String buildingName, boolean isPublic,
		OffsetDateTime lastModifiedAt, boolean stale, long pendingReinspectionCount) {
}
