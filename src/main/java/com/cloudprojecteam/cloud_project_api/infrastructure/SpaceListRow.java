package com.cloudprojecteam.cloud_project_api.infrastructure;

import java.time.OffsetDateTime;
import java.util.UUID;

public record SpaceListRow(UUID id, String name, UUID buildingId, String buildingName, boolean isPublic,
		OffsetDateTime lastModifiedAt, long pendingReinspectionCount) {
}
