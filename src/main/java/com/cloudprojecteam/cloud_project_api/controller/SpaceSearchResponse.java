package com.cloudprojecteam.cloud_project_api.controller;

import java.time.OffsetDateTime;
import java.util.List;

public record SpaceSearchResponse(OffsetDateTime searchedAt, int total, List<SpaceCandidate> candidates,
		List<AlternativeInfo> alternatives) {
}
