package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.domain.ReinspectionCategory;
import com.cloudprojecteam.cloud_project_api.domain.ReinspectionRequest;
import java.time.OffsetDateTime;
import java.util.Set;
import java.util.UUID;

public record ReinspectionRequestInfo(UUID id, Set<ReinspectionCategory> categories, String detail,
		OffsetDateTime createdAt) {

	public static ReinspectionRequestInfo from(ReinspectionRequest request) {
		return new ReinspectionRequestInfo(request.getId(), request.getCategories(), request.getDetail(),
				request.getCreatedAt());
	}

}
