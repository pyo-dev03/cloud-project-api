package com.cloudprojecteam.cloud_project_api.controller;

import com.cloudprojecteam.cloud_project_api.domain.Space;

public record Impressions(String pros, String cons, String note) {

	public static Impressions from(Space space) {
		return new Impressions(space.impressions().pros(), space.impressions().cons(), space.impressions().note());
	}

}
