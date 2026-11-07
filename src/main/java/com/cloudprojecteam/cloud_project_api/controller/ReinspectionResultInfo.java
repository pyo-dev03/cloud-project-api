package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.domain.ReinspectionCategory;
import com.cloudprojecteam.cloud_project_api.service.SpaceView;
import java.time.OffsetDateTime;
import java.util.List;

public record ReinspectionResultInfo(List<ReinspectionCategory> categories, String result,
		OffsetDateTime resolvedAt) {

	public static ReinspectionResultInfo from(SpaceView.ResultView view) {
		return new ReinspectionResultInfo(view.categories(), view.result(), view.resolvedAt());
	}

}
