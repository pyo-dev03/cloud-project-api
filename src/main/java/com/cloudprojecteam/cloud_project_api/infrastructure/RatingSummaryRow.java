package com.cloudprojecteam.cloud_project_api.infrastructure;

import java.util.UUID;

public record RatingSummaryRow(UUID spaceId, Double average, long count) {
}
