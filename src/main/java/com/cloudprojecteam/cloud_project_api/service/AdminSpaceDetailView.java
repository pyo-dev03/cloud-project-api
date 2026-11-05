package com.cloudprojecteam.cloud_project_api.service;

import com.cloudprojecteam.cloud_project_api.domain.Photo;
import com.cloudprojecteam.cloud_project_api.domain.ReinspectionRequest;
import com.cloudprojecteam.cloud_project_api.domain.Space;
import com.cloudprojecteam.cloud_project_api.domain.SpaceHistory;
import java.util.List;

public record AdminSpaceDetailView(Space space, List<Photo> photos, SpaceHistory history,
		List<ReinspectionRequest> pendingReinspections) {
}
