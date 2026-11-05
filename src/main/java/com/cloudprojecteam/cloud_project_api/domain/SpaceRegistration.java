package com.cloudprojecteam.cloud_project_api.domain;

import java.util.UUID;

public record SpaceRegistration(String surveyorEmail, UUID buildingId, SpaceLocation location, SpacePhotoRefs photos,
		SpaceRules rules, SpaceFacilities facilities, SpaceImpressions impressions) {
}
